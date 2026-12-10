package com.peter.peterutils.general.chatalerts;

import com.carnage.modernui.core.GuiModule;
import com.carnage.modernui.core.GuiSetting;
import com.peter.peterutils.CpsColorPickerScreen;
import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsHudScreen;
import com.peter.peterutils.general.cosmetics.NickHider;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;

public final class CustomChatAlerts {
    private static final ChatAlertState STATE = new ChatAlertState(System::nanoTime);
    private static ClientLevel level;
    private static ChatAlertsConfig.Alert activeAlert;

    private CustomChatAlerts() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(CustomChatAlerts::syncLevel);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { clear(); level = null; });
        // Fabric supplies the displayed line, including sender decoration, after blocked messages are filtered.
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay) receive(message); });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, type, time) -> receive(message));
    }

    private static void syncLevel(Minecraft client) {
        if (client.level != level) { clear(); level = client.level; }
    }

    private static void clear() { STATE.clear(); activeAlert = null; }

    private static void receive(Component message) {
        var config = ChatAlertsConfig.get();
        if (!config.enabled) return;
        Minecraft client = Minecraft.getInstance();
        if (!client.isSameThread() || client.player == null || client.level == null) return;
        syncLevel(client);
        var alert = config.match(message.getString(), NickHider::hide);
        if (alert != null && STATE.receive(true, NickHider.hide(alert.trigger), alert.title,
            NickHider.hide(message.getString()), alert.seconds)) activeAlert = alert;
    }

    public static void setEnabled(boolean enabled) {
        ChatAlertsConfig.get().enabled = enabled;
        ChatAlertsConfig.get().save();
        clear();
    }

    private static void preview() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null) return;
        syncLevel(client);
        var alert = ChatAlertsConfig.get().selected();
        if (alert == null) return;
        STATE.preview(alert.title, alert.trigger, alert.seconds);
        activeAlert = alert;
        MinecraftGuiAccess.setScreen(client, null);
    }

    public static void render(GuiGraphicsExtractor graphics, Minecraft client) {
        syncLevel(client);
        var config = ChatAlertsConfig.get();
        String text = STATE.text();
        var alert = activeAlert;
        if (text == null || alert == null || ((!config.enabled || !alert.enabled) && !STATE.isPreview()) || client.player == null || client.level == null
            || MinecraftGuiAccess.hudHidden(client) || MinecraftGuiAccess.screen(client) instanceof PeterUtilsHudScreen) return;
        // Fit long pasted titles at every GUI scale without moving the title's center.
        float scale = (float) Math.min(alert.scale, Math.max(1, graphics.guiWidth() - 16) / (double) Math.max(1, client.font.width(text)));
        graphics.pose().pushMatrix();
        graphics.pose().translate(graphics.guiWidth() / 2f, graphics.guiHeight() / 2f);
        graphics.pose().scale(scale, scale);
        graphics.text(client.font, text, -client.font.width(text) / 2, -client.font.lineHeight / 2,
            0xFF000000 | alert.textRgb, true);
        graphics.pose().popMatrix();
    }

    public static GuiModule module(Screen parent) {
        var config = ChatAlertsConfig.get();
        var module = new GuiModule("custom-chat-alerts", "Custom Chat Alerts", "Create multiple exact-message alerts with their own titles and styles.",
            "General", false, () -> config.enabled, CustomChatAlerts::setEnabled);
        module.add(new GuiSetting.Action("add", "+ Add alert", () -> { config.addAlert(); config.save(); }));
        module.add(new GuiSetting.Mode("alert", "Editing alert", config::labels, config::selectedLabel,
            value -> { config.selectLabel(value); config.save(); })
            .description("All enabled alerts are checked. If triggers are identical, the first enabled alert is used."));
        module.add(new GuiSetting.Text("name", "Alert name", false, 48, () -> config.selected().name,
            value -> { config.selected().name = value; config.save(); }).visibleWhen(() -> config.selected() != null));
        module.add(new GuiSetting.Toggle("alert-enabled", "This alert enabled", () -> config.selected().enabled,
            value -> {
                var alert = config.selected();
                alert.enabled = value;
                if (!value && activeAlert == alert) clear();
                config.save();
            }).visibleWhen(() -> config.selected() != null));
        module.add(new GuiSetting.Text("trigger", "Exact chat message", false, 1024, () -> config.selected().trigger,
            value -> { config.selected().trigger = value; config.save(); })
            .visibleWhen(() -> config.selected() != null)
            .description("Paste the full line, including any sender prefix. Matches case and punctuation; color codes and outer whitespace are ignored."));
        module.add(new GuiSetting.Text("title", "Title text", false, 160, () -> config.selected().title,
            value -> { config.selected().title = value; config.save(); }).visibleWhen(() -> config.selected() != null)
            .description("Leave blank to display the matching message itself."));
        module.add(new GuiSetting.Number("duration", "Duration", 0.5, 30, false, "s", () -> config.selected().seconds,
            value -> { config.selected().seconds = value; config.save(); }).visibleWhen(() -> config.selected() != null));
        module.add(new GuiSetting.Number("scale", "Title size", 0.5, 4, false, "x", () -> config.selected().scale,
            value -> { config.selected().scale = value; config.save(); }).visibleWhen(() -> config.selected() != null));
        module.add(new GuiSetting.Color("color", "Title color", () -> 0xFF000000 | config.selected().textRgb,
            value -> { config.selected().textRgb = value & 0xFFFFFF; config.save(); })
            .withPicker(() -> MinecraftGuiAccess.setScreen(Minecraft.getInstance(), new CpsColorPickerScreen(parent,
                "Chat Alert Color", () -> config.selected().textRgb, value -> config.selected().textRgb = value & 0xFFFFFF, config::save)))
            .visibleWhen(() -> config.selected() != null));
        module.add(new GuiSetting.Action("preview", "Preview title", CustomChatAlerts::preview)
            .visibleWhen(() -> config.selected() != null)
            .description("Closes this menu to preview the title in-game. Also works while this module is off."));
        module.add(new GuiSetting.Action("delete", "Delete this alert", () -> {
            config.deleteSelected();
            clear();
            config.save();
        }).visibleWhen(() -> config.selected() != null));
        return module;
    }
}
