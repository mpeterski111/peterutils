package com.peter.peterutils.general.autoclicker;

import com.peter.peterutils.MinecraftGuiAccess;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import com.peter.peterutils.mixin.general.autoclicker.KeyMappingAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import com.peter.peterutils.ChatMessages;
import com.mojang.blaze3d.platform.InputConstants;




/**
 * Autoclicker: unlike M4Macro (which clicks on its own once enabled), this
 * module does nothing on its own. It intercepts your REAL physical left
 * mouse button:
 *
 *   - toggle OFF (default): holding left-click does nothing at all - real
 *     clicking is fully suppressed, every tick, regardless of mouse state.
 *   - toggle ON: holding left-click pulses clicks at the configured cps.
 *   - toggling OFF mid-hold stops clicking immediately, even though the
 *     mouse button is still physically down.
 *
 * The toggle key is polled manually (raw GLFW code from AutoclickerConfig),
 * same pattern as M4Macro's toggle - not a registered KeyMapping, so it
 * won't show up in vanilla Controls.
 *
 * Timing is tick-synchronized, not wall-clock. Minecraft ticks at a fixed
 * 20/sec, and real input (yours, or any other clicker) gets processed on
 * that same cadence - a genuine 20cps click lands once per tick, every
 * tick. A System.currentTimeMillis()-based timer drifts against that tick
 * boundary and produces a visibly slower, uneven swing than real clicking
 * at the same configured rate. Accumulating a fractional "clicks per tick"
 * value and firing whenever it crosses 1.0 keeps us locked to the tick
 * clock instead, matching vanilla's own input cadence.
 *
 * We also do NOT gate on the swing animation. Vanilla's own swing() always
 * restarts the animation on every click, even if the previous swing hasn't
 * finished - that's what a real fast clicker looks like. Waiting for the
 * previous swing to finish before allowing the next click (an earlier
 * approach) doesn't reproduce vanilla behavior; it just imposes an
 * artificial ceiling around ~3cps that vanilla itself doesn't have.
 */
public class AutoclickerClient implements ClientModInitializer {

    private boolean toggleKeyWasDown = false;
    private double tickAccumulator = 0.0;

    // True whenever we're actively pulsing (enabled + mouse held) this tick.
    // Read by MinecraftAttackMixin to know when to bypass the air-swing
    // miss-penalty delay - so we only touch that behavior while Autoclicker
    // itself is driving the clicks, never during normal manual play.
    private static volatile boolean pulsingThisTick = false;


    public static boolean isPulsing() {
        return pulsingThisTick;
    }

    // Diagnostic-only state, so we log on CHANGE instead of spamming every tick.
    private Boolean lastLoggedMouseHeld = null;
    private Boolean lastLoggedShouldPulse = null;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            AutoclickerConfig cfg = AutoclickerConfig.get();

            handleToggleKey(client, cfg);
            handleClicking(client, cfg);
        });

        AutoclickerMod.LOGGER.info("[Autoclicker] Client initialized.");
    }

    private void handleToggleKey(Minecraft client, AutoclickerConfig cfg) {
        if (cfg.toggleKeyCode == -1) {
            toggleKeyWasDown = false;
            return;
        }

        boolean keyDown = com.peter.peterutils.MinecraftVersionCompat.isKeyDown(client, cfg.toggleKeyCode);
        if (MinecraftGuiAccess.screen(client) != null) {
            // Keep the edge-detection latch synchronized while typing. Without
            // this, closing chat while the key is still held looks like a new
            // press on the first gameplay tick and toggles the autoclicker.
            toggleKeyWasDown = keyDown;
            return;
        }
        if (keyDown && !toggleKeyWasDown) {
            cfg.enabled = !cfg.enabled;
            cfg.save();
            AutoclickerMod.LOGGER.info("[Autoclicker] Toggle key pressed. enabled={} mode={} cps={}-{} toggleKeyCode={}",
                    cfg.enabled, cfg.mode, cfg.minCps, cfg.maxCps, cfg.toggleKeyCode);
            if (client.player != null) {
                client.player.sendSystemMessage(
                        ChatMessages.grey(cfg.enabled ? "Autoclicker> Enabled" : "Autoclicker> Disabled")
                );
            }
        }
        toggleKeyWasDown = keyDown;
    }

    private void handleClicking(Minecraft client, AutoclickerConfig cfg) {
        if (client.player == null || MinecraftGuiAccess.screen(client) != null) {
            return;
        }

        boolean mouseHeld = client.mouseHandler.isLeftPressed();

        if (!Boolean.valueOf(mouseHeld).equals(lastLoggedMouseHeld)) {
            AutoclickerMod.LOGGER.info("[Autoclicker] mouseHeld changed to {}", mouseHeld);
            lastLoggedMouseHeld = mouseHeld;
        }

        boolean shouldPulse = cfg.enabled && mouseHeld;
        if (!Boolean.valueOf(shouldPulse).equals(lastLoggedShouldPulse)) {
            AutoclickerMod.LOGGER.info("[Autoclicker] shouldPulse changed to {} (enabled={}, mouseHeld={}, cps={}-{})",
                    shouldPulse, cfg.enabled, mouseHeld, cfg.minCps, cfg.maxCps);
            lastLoggedShouldPulse = shouldPulse;
        }

        if (!shouldPulse) {
            // We never call setDown(true) ourselves - we only ever call
            // click() to register discrete attacks, which is independent of
            // isDown(). So there's nothing of ours to clean up here, and we
            // must NOT touch setDown() at all: this used to unconditionally
            // call setDown(false) every tick whenever the mod isn't pulsing
            // (including whenever the feature is simply toggled off), which
            // fights vanilla's own mouse-button handling and blocks real
            // mining/attacking - mining checks keyAttack.isDown() every tick
            // to know whether to keep breaking the block you're looking at,
            // and this was resetting it to false right after vanilla set it
            // true from your actual physical click.
            tickAccumulator = 0.0;
            pulsingThisTick = false;
            return;
        }

        pulsingThisTick = true;

        int cps = cfg.randomCps();

        // Ticks run at a fixed 20/sec, but real clicking isn't limited to one
        // attack per tick: Minecraft's handleKeybinds() drains ALL queued
        // clicks in a single tick via `while (consumeClick())`, so clicking
        // faster than 20/sec makes multiple clicks (and multiple swings)
        // land within the same tick. A cap of "at most 1 click per tick" -
        // which cps=20 average produced before - is strictly slower than
        // that and reads as visibly slower/less twitchy than real fast
        // clicking, even at the same nominal cps.
        //
        // Accumulate cps/20 credit per tick and drain it in a while loop
        // instead of a single if, so any credit above 1.0 fires multiple
        // clicks in that same tick rather than being spread out over
        // multiple ticks. At cps=20 this is still ~1/tick; at cps=40 it's
        // ~2/tick; at cps=13 it's mostly 1/tick with an extra one every so
        // often - same uneven, bursty landing pattern real clicking has.
        tickAccumulator += cps / 20.0;
        while (tickAccumulator >= 1.0) {
            tickAccumulator -= 1.0;

            // Directly manipulate the KeyMapping instance we already have,
            // instead of going through the static KeyMapping.click(Key)
            // lookup - that lookup depends on KeyBindingHelper.getBoundKeyOf()
            // resolving to exactly the right entry in KeyMapping's internal
            // ALL map, which is an extra layer of indirection we don't need
            // when we already hold the exact KeyMapping instance
            // (client.options.keyAttack). KeyMappingAccessor exposes the
            // private clickCount field directly - consumeClick() (called by
            // Minecraft's own handleKeybinds()) drains this exact counter to
            // trigger startAttack(), so incrementing it here has the same
            // effect click() would, without depending on key-resolution
            // working correctly.
            //
            // We also toggle isDown true->false around the click, mirroring
            // what a real press/release cycle does via MouseHandler.onPress().
            // isDown() isn't required for consumeClick()/startAttack() to
            // fire, but this keeps our synthetic input closer to what real
            // hardware input actually produces, in case anything else -
            // other mods, or server-side detection - inspects isDown().
            KeyMapping key = client.options.keyAttack;
            KeyMappingAccessor accessor = (KeyMappingAccessor) key;
            key.setDown(true);
            accessor.setClickCount(accessor.getClickCount() + 1);
            key.setDown(false);


            AutoclickerMod.LOGGER.info("[Autoclicker] PULSE - click() fired. cps={}", cps);
        }
    }
}

