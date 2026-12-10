package com.peter.peterutils.general.fullbright;

import com.carnage.modernui.core.GuiModule;
import com.carnage.modernui.core.GuiSetting;
import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.MinecraftVersionCompat;
import com.peter.peterutils.general.input.ToggleKey;
import com.peter.peterutils.general.notifications.ToggleNotifications;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;

public final class Fullbright {
    private Fullbright() { }

    public static void register() {
        var key = new ToggleKey();
        FullbrightConfig.get();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            var config = FullbrightConfig.get();
            boolean down = config.toggleKeyCode != -1 && MinecraftVersionCompat.isKeyDown(client, config.toggleKeyCode);
            if (key.update(down, client.isWindowActive() && MinecraftGuiAccess.screen(client) == null)) {
                setEnabled(!config.enabled);
                if (client.player != null) ToggleNotifications.toggle("Fullbright", config.enabled);
            }
        });
    }

    public static void setEnabled(boolean enabled) {
        var config = FullbrightConfig.get();
        config.enabled = enabled;
        config.save();
    }

    public static GuiModule module() {
        var config = FullbrightConfig.get();
        var module = new GuiModule("fullbright", "Fullbright", "Brightens dark areas without changing your brightness setting.",
            "Render", false, () -> config.enabled, Fullbright::setEnabled);
        module.add(new GuiSetting.Keybind("keybind", "Keybind", () -> config.toggleKeyCode == -1 ? 0 : config.toggleKeyCode,
            value -> { config.toggleKeyCode = value == 0 ? -1 : value; config.save(); }));
        return module;
    }

    public static void apply(LightmapRenderState state, boolean enabled) {
        if (!enabled) return;
        state.ambientColor = LightmapRenderStateExtractor.WHITE;
        state.darknessEffectScale = 0;
        state.bossOverlayWorldDarkening = 0;
    }
}
