package com.peter.peterutils.dungeons.m4macro;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.general.input.ToggleKey;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import com.peter.peterutils.ChatMessages;
import com.mojang.blaze3d.platform.InputConstants;

/**
 * GUI-driven: the toggle key is bound entirely through PeterUtilsConfigScreen
 * (stored as a raw GLFW code in M4MacroConfig.toggleKeyCode) rather than a
 * registered Fabric KeyMapping, so it won't show up in vanilla Controls -
 * it's polled manually each tick, edge-triggered, and only while no screen
 * is open (so it doesn't fire while you're typing/rebinding in the GUI).
 */
public class M4MacroClient implements ClientModInitializer {

    private final ToggleKey toggleKey = new ToggleKey();
    // Tracks whether THIS class was the one holding keyUse down, so the
    // disabled branch only releases it if it was actually the one forcing
    // it - otherwise it was stomping real mouse input every tick even
    // while the macro was off.
    private boolean weForcedDown = false;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            M4MacroConfig cfg = M4MacroConfig.get();

            boolean keyDown = cfg.toggleKeyCode != -1
                    && com.peter.peterutils.MinecraftVersionCompat.isKeyDown(client, cfg.toggleKeyCode);
            if (toggleKey.update(keyDown, client.isWindowActive() && MinecraftGuiAccess.screen(client) == null)) {
                cfg.enabled = !cfg.enabled;
                cfg.save();
                if (client.player != null) {
                    client.player.sendSystemMessage(
                            ChatMessages.grey(cfg.enabled ? "M4Macro> Enabled" : "M4Macro> Disabled")
                    );
                }
            }

            if (cfg.enabled
                    && client.player != null
                    && MinecraftGuiAccess.screen(client) == null) {
                client.options.keyUse.setDown(true);
                weForcedDown = true;
            } else if (weForcedDown && client.options != null) {
                // Only release it here if we're the ones who forced it down.
                // Otherwise leave keyUse alone so vanilla mouse input can
                // manage its own state without being fought every tick.
                client.options.keyUse.setDown(false);
                weForcedDown = false;
            }
        });

        M4MacroMod.LOGGER.info("[M4Macro] Client initialized.");
    }

    public static boolean isEnabled() {
        return M4MacroConfig.get().enabled;
    }

    /**
     * Still called from ChatHudMixin on dungeon entry - flips the persisted
     * config off so the GUI toggle and in-GUI keybind both reflect it.
     */
    public static void disableFromDungeon() {
        M4MacroConfig cfg = M4MacroConfig.get();
        cfg.enabled = false;
        cfg.save();

        Minecraft client = Minecraft.getInstance();
        if (client.options != null) {
            client.options.keyUse.setDown(false);
        }
        if (client.player != null) {
            client.player.sendSystemMessage(
                    ChatMessages.grey("M4Macro> Disabled: dungeon entry detected")
            );
        }
    }

}
