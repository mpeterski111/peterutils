package com.peter.peterutils.f7.autoss;
import com.peter.peterutils.ChatMessages;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Converted from Yarn to Mojang mappings during the merge.
 * Renames applied: MinecraftClient -> Minecraft, Text -> Component,
 * Hand -> InteractionHand, Vec3d -> Vec3, getYaw/setYaw -> getYRot/setYRot,
 * getPitch/setPitch -> getXRot/setXRot, getEyePos -> getEyePosition,
 * swingHand -> swing, isSneaking -> isShiftKeyDown,
 * sendMessage(Text, boolean) -> sendSystemMessage(Component) [26.1: displayClientMessage removed],
 * getTranslationKey() -> getDescriptionId().
 *
 * REWRITE: all camera-rotation logic removed. AutoSS no longer moves the
 * player's view at all — it purely watches the player's own aim (via
 * isLookingAt, a yaw/pitch comparison, same one triggerAutoStart already
 * used) and clicks the next queued button the instant the player's own
 * crosshair lands on it. No beginRotation/updateRotation/easing/jitter,
 * no rotationDurationMs — cfg.delay is now just a minimum-ms-between-clicks
 * debounce, not a rotation duration.
 *
 * REWRITE: sequence tracking simplified from a per-round reconstruction
 * (the old roundSequence, rebuilt from scratch each round by watching that
 * round's replay flashes) to reading directly off prophecy, the permanent
 * first-discovery-order list. This matches how the puzzle actually works —
 * each stage always replays every previously-revealed button plus exactly
 * one new one, so prophecy as it stands right now IS the current stage's
 * full click order, with no separate reconstruction needed. This also
 * sidesteps a packet-ordering bug class entirely (a past note mentions
 * ChunkDeltaUpdateS2CPacket bundling same-tick updates in position order
 * rather than reveal order, previously patched with anchoring logic that
 * didn't survive the merge): since only the one truly-new obsidianIndex per
 * round ever triggers a prophecy addition, a scrambled/bundled packet can't
 * corrupt the sequence the way it could when reconstructing per-round.
 */
public class AutoSSLogic {

    private static AutoSSLogic INSTANCE;
    public static AutoSSLogic get() {
        if (INSTANCE == null) INSTANCE = new AutoSSLogic();
        return INSTANCE;
    }

    // how close (in degrees) the player's aim must be to a button to count as "looking at it"
    private static final double AIM_TOLERANCE_DEG = 5.0;

    private static final int[][] OBSIDIANS = {
        {111,123,92},{111,123,93},{111,123,94},{111,123,95},
        {111,122,92},{111,122,93},{111,122,94},{111,122,95},
        {111,121,92},{111,121,93},{111,121,94},{111,121,95},
        {111,120,92},{111,120,93},{111,120,94},{111,120,95}
    };
    private static final int[][] BUTTONS = {
        {110,123,92},{110,123,93},{110,123,94},{110,123,95},
        {110,122,92},{110,122,93},{110,122,94},{110,122,95},
        {110,121,92},{110,121,93},{110,121,94},{110,121,95},
        {110,120,92},{110,120,93},{110,120,94},{110,120,95}
    };
    // aim points (block centers) used for direction checks — kept separate from
    // the click-target block positions above
    private static final double[][] BUTTONS_EXACT = {
        {111,123.5,92.5},{111,123.5,93.5},{111,123.5,94.5},{111,123.5,95.5},
        {111,122.5,92.5},{111,122.5,93.5},{111,122.5,94.5},{111,122.5,95.5},
        {111,121.5,92.5},{111,121.5,93.5},{111,121.5,94.5},{111,121.5,95.5},
        {111,120.5,92.5},{111,120.5,93.5},{111,120.5,94.5},{111,120.5,95.5}
    };
    private static final int[]    START_BUTTON       = {110, 121, 91};
    private static final double[] START_BUTTON_EXACT = {111, 121.5, 91.5};

    private volatile Block[] buttonState = new Block[16];
    // permanent record of every distinct button ever revealed, in true
    // first-discovery order. Doubles as both the "round ready" indicator
    // lookup AND the click sequence itself: since each stage always replays
    // every previously-revealed button plus exactly one new one, the full
    // required click order for the CURRENT stage is always just prophecy
    // as it stands right now — no separate per-round reconstruction needed.
    // This sidesteps a packet-ordering bug class entirely: a round's replay
    // flashes can arrive in any order and it still works, because only the
    // one truly-new obsidianIndex ever triggers an addition.
    private final List<Integer> prophecy  = new ArrayList<>();
    private boolean roundSolved = false;
    private long lastReset = 0;

    // Tick-driven "click when looked at" queue
    private final List<Integer> pendingQueue = new ArrayList<>();
    private long lastClickTime = 0;

    private volatile boolean solving = false;
    private volatile boolean debug = false;

    private AutoSSLogic() {
        Arrays.fill(buttonState, Blocks.AIR);
    }

    public void onChat(String message) {
        if (message.equals("[BOSS] Goldor: Who dares trespass into my domain?")) {
            resetSS();
            triggerAutoStart();
        }
    }

    public void onStartButtonInteraction(BlockPos pos) {
        if (!posMatches(pos, START_BUTTON)) return;
        long now = System.currentTimeMillis();
        if (now - lastReset < 500) return;
        resetSS();
        lastReset = now;
        sendChat("§aAutoSS> Successfully reset configuration");
    }

    public void onBlockChange(BlockPos pos, net.minecraft.world.level.block.state.BlockState newState) {
        handleBlock(pos, newState.getBlock());
    }

    public void onSectionBlocksUpdate(BlockPos pos, net.minecraft.world.level.block.state.BlockState newState) {
        handleBlock(pos, newState.getBlock());
    }

    private void handleBlock(BlockPos pos, Block block) {
        int buttonIndex = findIndex(BUTTONS, pos);
        if (buttonIndex != -1) {
            buttonState[buttonIndex] = block;
            dbg("§7[DBG] buttonState[" + buttonIndex + "]=" + block.getDescriptionId());
        }

        // The first not-yet-revealed button position doubles as the
        // "round ready" indicator: the server lights it up (STONE_BUTTON)
        // to signal the current stage should be replayed, then clears it
        // (AIR) once that stage's attempt window closes.
        int[] watchedButton = firstButtonNotInProphecy();
        if (watchedButton != null && posMatches(pos, watchedButton)) {
            if (block == Blocks.STONE_BUTTON) {
                dbg("§e[DBG] round indicator ON prophecy=" + prophecy);
                AutoSSConfig cfg = AutoSSConfig.get();
                dbg("§a[DBG] enabled=" + cfg.enabled + " atSS=" + isAtSS() + " solving=" + solving + " roundSolved=" + roundSolved);
                if (cfg.enabled && isAtSS() && !solving && !roundSolved && !prophecy.isEmpty()) {
                    startAutoSolve();
                }
            } else if (block == Blocks.AIR) {
                dbg("§7[DBG] round indicator OFF");
                if (!solving) {
                    roundSolved = false;
                }
            }
        }

        int obsidianIndex = findIndex(OBSIDIANS, pos);
        if (block == Blocks.SEA_LANTERN) {
            dbg("§b[DBG] sea_lantern at " + pos.getX() + "," + pos.getY() + "," + pos.getZ() + " obsIdx=" + obsidianIndex);
        }
        if (obsidianIndex == -1) return;
        if (block == Blocks.SEA_LANTERN) {
            // Each stage replays every previously-revealed button plus
            // exactly one new one. Order-independent by design: no matter
            // what order this stage's replay flashes arrive in, only the
            // one obsidianIndex NOT already in prophecy ever gets added —
            // so a scrambled/bundled packet can't corrupt the sequence.
            if (!prophecy.contains(obsidianIndex)) {
                prophecy.add(obsidianIndex);
                dbg("§b[DBG] new button revealed obsidian[" + obsidianIndex + "] prophecy=" + prophecy);
            } else {
                dbg("§7[DBG] replay flash for already-known obsidian[" + obsidianIndex + "] — no change");
            }
        }
    }

    /**
     * Queues up the current stage's full sequence to be clicked. Nothing is
     * clicked immediately — instead, each queued button is clicked the
     * moment the player looks at it (see {@link #onClientTick()}).
     */
    private void startAutoSolve() {
        if (solving) return;
        solving = true;
        pendingQueue.clear();
        pendingQueue.addAll(prophecy);
        lastClickTime = 0;
        dbg("§a[DBG] solver queued " + pendingQueue);
    }

    /**
     * Call this once per client tick (e.g. from ClientTickEvents.END_CLIENT_TICK).
     * If a solve is in progress, waits for the player's own aim to land on
     * the next queued button, then clicks it. Never moves the camera.
     */
    public void onClientTick() {
        if (!solving) return;

        if (pendingQueue.isEmpty()) {
            dbg("§a[DBG] solver done");
            solving = false;
            roundSolved = true;
            return;
        }

        if (!isAtSS()) {
            dbg("§c[DBG] not at SS — cancelling solve");
            solving = false;
            pendingQueue.clear();
            return;
        }

        AutoSSConfig cfg = AutoSSConfig.get();
        long now = System.currentTimeMillis();
        if (now - lastClickTime < cfg.delay) return; // minimum pacing between clicks

        int btnIdx = pendingQueue.get(0);
        if (!isLookingAt(BUTTONS_EXACT[btnIdx])) return; // wait for the player's own aim

        int[] pos = BUTTONS[btnIdx];
        dbg("§a[DBG] aimed at btn " + btnIdx + " — clicking");
        clickBtn(pos[0], pos[1], pos[2]);
        pendingQueue.remove(0);
        lastClickTime = now;
    }

    public void toggleDebug() {
        debug = !debug;
        sendChat(debug ? "§aAutoSS> Debug enabled" : "§cAutoSS> Debug disabled");
    }

    public void triggerAutoStart() {
        AutoSSConfig cfg = AutoSSConfig.get();
        if (!cfg.enabled || cfg.autoStart.isEmpty()) return;
        String[] parts = cfg.autoStart.split(",");
        for (String part : parts) {
            int delayMs;
            try { delayMs = Integer.parseInt(part.trim()); }
            catch (NumberFormatException e) {
                sendChat("§cAutoSS> Misconfigured Auto Start");
                return;
            }
            final int d = delayMs;
            Thread t = new Thread(() -> {
                sleep(d);
                if (isAtSS() && isLookingAt(START_BUTTON_EXACT)) {
                    clickBtn(START_BUTTON[0], START_BUTTON[1], START_BUTTON[2]);
                }
            }, "AutoSS-AutoStart");
            t.setDaemon(true);
            t.start();
        }
    }

    private void resetSS() {
        solving = false;
        pendingQueue.clear();
        prophecy.clear();
        roundSolved = false;
    }

    private boolean isAtSS() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        double dx = mc.player.getX() - 108.5;
        double dy = mc.player.getY() - 120.0;
        double dz = mc.player.getZ() - 94.0;
        return Math.sqrt(dx*dx + dy*dy + dz*dz) < 3.0;
    }

    /**
     * True if the player's current camera direction is aimed within
     * AIM_TOLERANCE_DEG of the given world point. This is a pure direction
     * check (yaw/pitch comparison) rather than a raycast, so it works even
     * if the target block isn't (yet) a raycastable/interactable block
     * client-side.
     */
    private boolean isLookingAt(double[] exact) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        double[] targetYawPitch = getYawPitch(exact[0], exact[1], exact[2]);
        float yaw   = getPlayerYaw();
        float pitch = getPlayerPitch();
        return yawDelta(yaw, (float) targetYawPitch[0]) < AIM_TOLERANCE_DEG
            && Math.abs(pitch - targetYawPitch[1]) < AIM_TOLERANCE_DEG;
    }

    private float getPlayerYaw() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null ? mc.player.getYRot() : 0f;
    }

    private float getPlayerPitch() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null ? mc.player.getXRot() : 0f;
    }

    private double[] getYawPitch(double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return new double[]{0, 0};
        Vec3 eye = mc.player.getEyePosition();
        double dx   = x - eye.x;
        double dy   = y - eye.y;
        double dz   = z - eye.z;
        double dist = Math.sqrt(dx*dx + dz*dz);
        double yaw  = Math.toDegrees(Math.atan2(-dx, dz));
        double pitch = Math.toDegrees(-Math.atan2(dy, dist));
        return new double[]{yaw, pitch};
    }

    private static float yawDelta(float a, float b) {
        float d = Math.abs(a - b) % 360;
        return d > 180 ? 360 - d : d;
    }

    private final java.util.concurrent.atomic.AtomicInteger interactSequence = new java.util.concurrent.atomic.AtomicInteger(0);

    private void clickBtn(int x, int y, int z) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.player == null || mc.getConnection() == null) return;
            BlockPos blockPos = new BlockPos(x, y, z);
            Vec3 hitVec = new Vec3(x + 0.875, y + 0.5, z + 0.5);
            BlockHitResult hitResult = new BlockHitResult(hitVec, Direction.WEST, blockPos, false);
            mc.getConnection().send(
                new net.minecraft.network.protocol.game.ServerboundUseItemOnPacket(
                    InteractionHand.MAIN_HAND,
                    hitResult,
                    interactSequence.incrementAndGet()
                )
            );
            AutoSSConfig cfg = AutoSSConfig.get();
            if (!mc.player.isShiftKeyDown() && !cfg.noSwing) {
                mc.player.swing(InteractionHand.MAIN_HAND);
            }
        });
    }

    private int[] firstButtonNotInProphecy() {
        for (int i = 0; i < BUTTONS.length; i++) {
            if (!prophecy.contains(i)) return BUTTONS[i];
        }
        return null;
    }

    private static int findIndex(int[][] array, BlockPos pos) {
        for (int i = 0; i < array.length; i++) {
            if (array[i][0] == pos.getX() &&
                array[i][1] == pos.getY() &&
                array[i][2] == pos.getZ())
                return i;
        }
        return -1;
    }

    private static boolean posMatches(BlockPos pos, int[] xyz) {
        return pos.getX() == xyz[0] && pos.getY() == xyz[1] && pos.getZ() == xyz[2];
    }

    private static void sleep(long ms) {
        if (ms <= 0) return;
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }

    private void dbg(String msg) {
        if (debug) sendChat(msg);
    }

    private static void sendChat(String msg) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.player != null) mc.player.sendSystemMessage(ChatMessages.grey(msg));
        });
    }
}
