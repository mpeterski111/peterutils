package com.peter.peterutils.f7.lightshelper;

import com.peter.peterutils.MinecraftGuiAccess;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import java.util.HashMap;
import java.util.Map;

public final class LightsHelper {
    private static final Map<BlockPos, BlockState> hidden = new HashMap<>();
    private static final java.util.Set<BlockPos> visible = new java.util.HashSet<>();
    private static boolean playingCustomSound;
    private static long lastClick;
    private static ClientLevel level;
    private static boolean active;
    private static boolean changingBlocks;
    private static int ticks;

    private LightsHelper() { }

    private static void syncLevel() {
        ClientLevel current = Minecraft.getInstance().level;
        if (current != level) {
            hidden.clear();
            visible.clear();
            active = false;
            ticks = 0;
            level = current;
        }
    }

    public static void onChat(String message) {
        if (!Minecraft.getInstance().isSameThread()) return;
        syncLevel();
        String plain = message.replaceAll("(?i)\\u00a7.", "").trim();
        // Start on boss entry so early device visits work before Goldor speaks.
        // Goldor remains a fallback if the helper missed Maxor's dialogue.
        if (plain.startsWith("[BOSS] Maxor:") || plain.startsWith("[BOSS] Goldor:")) {
            if (!active) ticks = 0;
            active = true;
        }
        if (plain.equalsIgnoreCase("The Core entrance is opening!")
            || plain.startsWith("[BOSS] Necron:") || plain.startsWith("[BOSS] Wither King:")) active = false;
    }

    public static boolean isHidden(BlockPos pos) {
        return LightsHelperConfig.get().enabled && active && hidden.containsKey(pos);
    }

    public static boolean shouldBlockUse(net.minecraft.world.phys.BlockHitResult hit) {
        BlockPos clicked = hit.getBlockPos();
        if (isHidden(clicked)) return true;
        if (level == null || level != Minecraft.getInstance().level) return false;
        // The side of a visible lever can border a hidden position. It is still
        // a valid lever click, not a click through the hidden lever onto its wall.
        if (visible.contains(clicked) || level.getBlockState(clicked).is(Blocks.LEVER)) return false;
        BlockPos inFront = clicked.relative(hit.getDirection());
        if (!isHidden(inFront)) return false;
        BlockState hiddenState = hidden.get(inFront);
        return hiddenState.is(Blocks.LEVER)
            && hiddenState.getValue(LeverBlock.FACE) == AttachFace.WALL
            && hiddenState.getValue(LeverBlock.FACING) == hit.getDirection();
    }

    /** Resolve a wall-face raycast back to the highlighted lever attached to that face. */
    public static BlockPos visibleLeverForWallHit(net.minecraft.world.phys.BlockHitResult hit) {
        if (level == null || level != Minecraft.getInstance().level) return null;
        BlockPos clicked = hit.getBlockPos();
        if (visible.contains(clicked)) return null;
        BlockPos inFront = clicked.relative(hit.getDirection());
        if (!visible.contains(inFront)) return null;
        BlockState state = level.getBlockState(inFront);
        if (!state.is(Blocks.LEVER) || state.getValue(LeverBlock.FACE) != AttachFace.WALL
            || state.getValue(LeverBlock.FACING) != hit.getDirection()) return null;
        return inFront;
    }

    // Retain authoritative server updates while keeping hidden levers as client-side air.
    public static boolean interceptUpdate(ClientLevel world, BlockPos pos, BlockState state) {
        if (changingBlocks || world != level || !isHidden(pos)) return false;
        hidden.put(pos.immutable(), state);
        if (!state.is(Blocks.LEVER)) {
            // Keep tracking this grid position if the server temporarily clears it.
            return false;
        }
        return true;
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            syncLevel();
            if (level == null) return;
            // Retain the device mask across chunk unload/reload until the core opens.
            if (!LightsHelperConfig.get().enabled || !active) {
                restore();
                return;
            }
            maintainHiddenLevers();
            drawHighlights(client);
            if (client.player == null || !hidden.isEmpty() || ticks++ % 10 != 0) return;
            BlockPos center = client.player.blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-8, -8, -8), center.offset(8, 8, 8))) {
                BlockState state = level.getBlockState(pos);
                if (!state.is(Blocks.LEVER) || state.getValue(LeverBlock.FACE) != AttachFace.WALL) continue;
                boolean alongX = state.getValue(LeverBlock.FACING).getStepZ() != 0;
                for (int spacingX = 1; spacingX <= 2; spacingX++) {
                    for (int spacingY = 1; spacingY <= 2; spacingY++) {
                        if (hideGrid(pos, state, alongX, spacingX, spacingY)) return;
                    }
                }
            }
        });
    }

    private static boolean hideGrid(BlockPos origin, BlockState first, boolean alongX, int dx, int dy) {
        // Origin is the lowest coordinate corner. Check all 20 before modifying any blocks.
        Map<BlockPos, BlockState> candidates = new HashMap<>();
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 5; col++) {
                BlockPos pos = origin.offset(alongX ? col * dx : 0, row * dy, alongX ? 0 : col * dx);
                BlockState state = level.getBlockState(pos);
                if (!state.is(Blocks.LEVER) || state.getValue(LeverBlock.FACE) != AttachFace.WALL
                    || state.getValue(LeverBlock.FACING) != first.getValue(LeverBlock.FACING)) return false;
                if (!keepLever(col, row)) candidates.put(pos, state);
            }
        }
        hidden.putAll(candidates);
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 5; col++) {
                if (keepLever(col, row)) visible.add(origin.offset(alongX ? col * dx : 0, row * dy, alongX ? 0 : col * dx));
            }
        }
        changingBlocks = true;
        try {
            for (BlockPos pos : candidates.keySet()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        } finally { changingBlocks = false; }
        return true;
    }

    public static boolean keepLever(int column, int row) {
        return ((column == 0 || column == 4) && (row == 0 || row == 3))
            || (column == 2 && (row == 1 || row == 2));
    }

    private static void maintainHiddenLevers() {
        // Chunk replacement can bypass ClientLevel.setBlock. Reapply the mask
        // and retain the newest lever state so disabling restores it correctly.
        changingBlocks = true;
        try {
            for (var entry : hidden.entrySet()) {
                if (!level.hasChunkAt(entry.getKey())) continue;
                BlockState current = level.getBlockState(entry.getKey());
                if (current.is(Blocks.LEVER)) {
                    entry.setValue(current);
                    level.setBlock(entry.getKey(), Blocks.AIR.defaultBlockState(), 3);
                } else if (!current.isAir()) {
                    entry.setValue(current);
                }
            }
        } finally { changingBlocks = false; }
    }

    private static void restore() {
        changingBlocks = true;
        try {
            hidden.forEach((pos, state) -> {
                if (level.hasChunkAt(pos) && level.getBlockState(pos).isAir()) level.setBlock(pos, state, 3);
            });
        } finally {
            changingBlocks = false;
            hidden.clear();
            visible.clear();
        }
    }

    private static void drawHighlights(Minecraft client) {
        var cfg = LightsHelperConfig.get();
        if (!cfg.highlight || MinecraftGuiAccess.hudHidden(client) || visible.isEmpty()) return;
        try (var collector = client.collectPerTickGizmos()) {
            for (BlockPos pos : visible) {
                if (!level.hasChunkAt(pos)) continue;
                BlockState state = level.getBlockState(pos);
                if (!state.is(Blocks.LEVER)) continue;
                var shape = state.getShape(level, pos);
                if (shape.isEmpty()) continue;
                net.minecraft.gizmos.Gizmos.cuboid(shape.bounds().move(pos).inflate(0.015),
                    net.minecraft.gizmos.GizmoStyle.strokeAndFill(0xFF000000 | (cfg.highlightRgb & 0xFFFFFF),
                        2f, 0x40000000 | (cfg.highlightRgb & 0xFFFFFF)));
            }
        }
    }

    public static void onLeverClick(BlockPos pos) {
        var cfg = LightsHelperConfig.get();
        if (!cfg.enabled || !active || !cfg.customSound || !visible.contains(pos)) return;
        long now = System.nanoTime();
        if (now - lastClick < 80_000_000L) return;
        lastClick = now;
        previewSound();
    }

    public static void previewSound() {
        var cfg = LightsHelperConfig.get();
        var id = net.minecraft.resources.Identifier.tryParse(cfg.soundId == null ? "" : cfg.soundId);
        var client = Minecraft.getInstance();
        if (id == null || !client.getSoundManager().getAvailableSounds().contains(id)) {
            if (client.player != null) client.player.sendSystemMessage(
                com.peter.peterutils.ChatMessages.grey("PA> Unknown sound ID: " + cfg.soundId));
            return;
        }
        playingCustomSound = true;
        try {
            client.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                net.minecraft.sounds.SoundEvent.createVariableRangeEvent(id),
                Math.clamp(cfg.pitchPercent / 100f, 0.5f, 2f), Math.clamp(cfg.volumePercent / 100f, 0f, 2f)));
        } finally { playingCustomSound = false; }
    }

    public static boolean muteSound(net.minecraft.client.resources.sounds.SoundInstance sound) {
        var cfg = LightsHelperConfig.get();
        if (playingCustomSound || !cfg.enabled || !active || !cfg.customSound || !cfg.muteVanilla || sound.isRelative()
            || !sound.getIdentifier().toString().equals("minecraft:block.lever.click")) return false;
        BlockPos pos = BlockPos.containing(sound.getX(), sound.getY(), sound.getZ());
        return visible.contains(pos) || hidden.containsKey(pos);
    }
}
