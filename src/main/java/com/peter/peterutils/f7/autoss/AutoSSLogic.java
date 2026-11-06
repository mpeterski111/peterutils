package com.peter.peterutils.f7.autoss;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.ChatMessages;
import com.peter.peterutils.f7.terminaltimes.TerminalTimes;
import com.peter.peterutils.mixin.f7.autoss.MinecraftUseAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Java port of Noamm9's CC0 SimonSays triggerbot and click tracking.
 * Source: NoammAddons/26.1.2, features/impl/floor7/devices/SimonSays.kt.
 * PeterUtils adds optional rotations and retains its delay/no-swing settings.
 * Upstream party-chat alerts are not part of this triggerbot integration.
 */
public final class AutoSSLogic {
    private static final AutoSSLogic INSTANCE = new AutoSSLogic();
    public static AutoSSLogic get() { return INSTANCE; }
    private static final BlockPos START = new BlockPos(110, 121, 91);
    private static final BlockPos CHECK = new BlockPos(110, 120, 93);
    private final SimonSequence sequence = new SimonSequence();
    private ClientLevel level;
    private boolean goldor, automaticClick, wasEnabled, sawFlash;
    private long serverTick, lastClickNanos;
    private int quietTicks;
    private long clientTick;
    private int startClicksRemaining;
    private long nextStartClickTick;
    private BlockPos rotationTarget;
    private float rotationStartYaw, rotationStartPitch;
    private int rotationTick, rotationTicks;
    private AutoSSLogic() { }
    private void syncWorld() {
        var current = Minecraft.getInstance().level;
        if (level != current) {
            level = current; goldor = false; serverTick = 0; reset();
        }
    }
    private void reset() {
        sequence.reset(); lastClickNanos = 0; quietTicks = 0; sawFlash = false;
        startClicksRemaining = 0;
        rotationTarget = null;
    }
    public void onChat(String message) {
        if (!Minecraft.getInstance().isSameThread()) return;
        syncWorld();
        String plain = message.replaceAll("(?i)\\u00a7.", "").trim();
        if (plain.equals("[BOSS] Goldor: Who dares trespass into my domain?")) {
            reset(); goldor = true; triggerAutoStart();
        } else if (plain.equalsIgnoreCase("The Core entrance is opening!")
            || plain.startsWith("[BOSS] Necron:") || plain.startsWith("[BOSS] Wither King:")) {
            goldor = false; reset();
        }
    }
    public void onServerTick() {
        syncWorld(); serverTick++;
        if (!goldor || level == null || !AutoSSConfig.get().enabled) return;
        // Upstream reset detection: no flashes for 12 server ticks and no buttons.
        for (int i = 0; i < 16; i++) {
            if (!level.getBlockState(obsidian(i)).is(Blocks.OBSIDIAN)) {
                quietTicks = 12; sawFlash = true; return;
            }
        }
        if (--quietTicks > 0 || !sawFlash) return;
        for (int i = 0; i < 16; i++) if (!level.getBlockState(button(i)).isAir()) return;
        sequence.reset(); sawFlash = false;
        rotationTarget = null;
    }
    public void onBlockChange(BlockPos pos, BlockState state) { handleBlock(pos, state); }
    public void onSectionBlocksUpdate(BlockPos pos, BlockState state) { handleBlock(pos, state); }
    private void handleBlock(BlockPos pos, BlockState state) {
        if (!Minecraft.getInstance().isSameThread()) return;
        syncWorld();
        if (!goldor || !AutoSSConfig.get().enabled) return;
        int i = index(pos, 111);
        if (i >= 0 && state.is(Blocks.SEA_LANTERN)) sequence.flash(i, AutoSSConfig.get().ssSkip);
        if (pos.equals(CHECK)) {
            if (state.isAir()) sequence.buttonsRemoved();
            else if (state.is(Blocks.STONE_BUTTON)) sequence.buttonsReady();
        }
    }
    /** True cancels a wrong/duplicate click; manual and automatic clicks use the same tracker. */
    public boolean onInteraction(BlockPos pos) {
        var client = Minecraft.getInstance();
        if (!client.isSameThread() || !goldor || !AutoSSConfig.get().enabled || level == null) return false;
        if (pos.equals(START)) {
            sequence.reset(); rotationTarget = null;
            return false;
        }
        if (!level.getBlockState(pos).is(Blocks.STONE_BUTTON)) return false;
        boolean cancelled = sequence.click(index(pos, 110), serverTick, AutoSSConfig.get().blockWrongClicks,
            client.player != null && client.player.isShiftKeyDown());
        if (!cancelled) lastClickNanos = System.nanoTime();
        return cancelled;
    }

    public void onRightClick(BlockPos pos) {
        if (START.equals(pos) && Minecraft.getInstance().isSameThread()) {
            syncWorld();
            if (goldor) TerminalTimes.markSimonSaysStarted(level);
        }
    }
    public void onClientTick() {
        clientTick++;
        syncWorld();
        var cfg = AutoSSConfig.get();
        var client = Minecraft.getInstance();
        if (!cfg.enabled) {
            if (wasEnabled) reset();
            wasEnabled = false; return;
        }
        wasEnabled = true;
        if (!goldor || client.player == null || level == null) {
            startClicksRemaining = 0; rotationTarget = null;
            return;
        }
        // Match NoammAddons: once the opening dialogue schedules the burst,
        // issue normal right-clicks every configured number of client ticks.
        // Only the initial scheduling requires the crosshair on the start button.
        if (startClicksRemaining > 0 && clientTick >= nextStartClickTick) {
            click();
            startClicksRemaining--;
            nextStartClickTick = clientTick + Math.clamp(cfg.startClickDelay, 1, 25);
            return;
        }
        if (MinecraftGuiAccess.screen(client) != null) { rotationTarget = null; return; }
        long now = System.nanoTime();
        int expected = sequence.expected();
        int returnIndex = sequence.returnTarget();
        if (cfg.rotations && !cfg.noRotate && returnIndex >= 0
            && (expected < 0 || !level.getBlockState(button(expected)).is(Blocks.STONE_BUTTON))) {
            BlockPos first = button(returnIndex);
            if (client.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(first))
                <= Math.pow(client.player.blockInteractionRange() + 1, 2)) {
                rotateTowards(first, cfg.rotationSpeed);
            }
            // Pre-aim only: the next round must reveal its sequence and restore buttons before clicking.
            return;
        }
        if (expected < 0) { rotationTarget = null; return; }
        if (!sequence.canTrigger(serverTick)) return;
        BlockPos target = button(expected);
        if (!level.getBlockState(target).is(Blocks.STONE_BUTTON)) return;
        if (client.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(target))
            > Math.pow(client.player.blockInteractionRange() + 1, 2)) return;
        if (cfg.noRotate) {
            rotationTarget = null;
            if (now - lastClickNanos >= Math.max(0, cfg.delay) * 1_000_000L) click(target);
            return;
        }
        if (cfg.rotations && !rotateTowards(target, cfg.rotationSpeed)) return;
        if (!cfg.rotations) rotationTarget = null;
        if (now - lastClickNanos < Math.max(0, cfg.delay) * 1_000_000L) return;
        if (cfg.rotations) click(target);
        else if (target.equals(selection())) click();
    }
    private BlockPos selection() {
        var hit = Minecraft.getInstance().hitResult;
        return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK ? block.getBlockPos() : null;
    }
    private boolean rotateTowards(BlockPos target, int speed) {
        var client = Minecraft.getInstance();
        Vec3 delta = new Vec3(target.getX() + 0.875, target.getY() + 0.5, target.getZ() + 0.5)
            .subtract(client.player.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, Math.hypot(delta.x, delta.z)));
        if (!target.equals(rotationTarget)) {
            rotationTarget = target;
            rotationStartYaw = client.player.getYRot();
            rotationStartPitch = client.player.getXRot();
            double angle = Math.hypot(Mth.wrapDegrees(yaw - rotationStartYaw), pitch - rotationStartPitch);
            // Keep even short moves spread across enough frames to avoid one large
            // middle-tick jump. The duration also caps the cosine curve's peak
            // velocity at approximately the configured degrees per tick.
            rotationTicks = Math.max(5, (int) Math.ceil(
                angle * Math.PI / (2 * Math.clamp(speed, 1, 180))));
            rotationTick = 0;
        }
        float t = Math.min(1f, ++rotationTick / (float) rotationTicks);
        // Cosine easing distributes the turn across the whole duration. The old
        // quintic curve put most of short rotations into a single client tick.
        float eased = (float) ((1.0 - Math.cos(Math.PI * t)) * 0.5);
        client.player.setYRot(rotationStartYaw + Mth.wrapDegrees(yaw - rotationStartYaw) * eased);
        client.player.setXRot(Mth.clamp(rotationStartPitch + (pitch - rotationStartPitch) * eased, -90f, 90f));
        client.hitResult = client.player.pick(client.player.blockInteractionRange(), 1f, false);
        return t >= 1f;
    }
    private void click() {
        automaticClick = true;
        try { ((MinecraftUseAccessor) Minecraft.getInstance()).peterutils$startUseItem(); }
        finally { automaticClick = false; }
    }
    private void click(BlockPos target) {
        var client = Minecraft.getInstance();
        if (client.player == null || client.gameMode == null) return;
        if (AutoSSConfig.get().noRotate && AutoSSConfig.get().showNoRotateToPlayers) {
            Vec3 delta = new Vec3(target.getX() + 0.875, target.getY() + 0.5, target.getZ() + 0.5)
                .subtract(client.player.getEyePosition());
            float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
            float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, Math.hypot(delta.x, delta.z)));
            client.player.connection.send(new ServerboundMovePlayerPacket.Rot(
                yaw, pitch, client.player.onGround(), client.player.horizontalCollision));
        }
        var hit = new BlockHitResult(
            new Vec3(target.getX() + 0.875, target.getY() + 0.5, target.getZ() + 0.5),
            Direction.WEST, target, false);
        automaticClick = true;
        try {
            client.gameMode.useItemOn(client.player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
            if (!AutoSSConfig.get().noSwing) com.peter.peterutils.MinecraftVersionCompat.swingMainHand(client.player);
        } finally { automaticClick = false; }
    }
    public boolean suppressSwing() { return automaticClick && AutoSSConfig.get().noSwing; }
    public void triggerAutoStart() {
        var cfg = AutoSSConfig.get();
        if (!cfg.enabled || !goldor || !cfg.autoStartOnAim || !START.equals(selection())) return;
        startClicksRemaining = Math.clamp(cfg.startClicks, 1, 10);
        nextStartClickTick = clientTick;
    }
    private static int index(BlockPos pos, int x) {
        if (pos.getX() != x || pos.getY() < 120 || pos.getY() > 123 || pos.getZ() < 92 || pos.getZ() > 95) return -1;
        return (pos.getY() - 120) * 4 + pos.getZ() - 92;
    }
    private static BlockPos obsidian(int i) { return new BlockPos(111, 120 + i / 4, 92 + i % 4); }
    private static BlockPos button(int i) { return obsidian(i).west(); }
    public void toggleDebug() { sendChat("PA> AutoSS: expected button " + sequence.expected() + ", stage " + sequence.stage()); }
    private static void sendChat(String text) {
        var client = Minecraft.getInstance();
        if (client.player != null) client.player.sendSystemMessage(ChatMessages.grey(text));
    }
}
