package com.peter.peterutils.dungeons.warpcooldown;

import com.carnage.modernui.core.GuiModule;
import com.carnage.modernui.core.GuiSetting;
import com.peter.peterutils.CpsColorPickerScreen;
import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.dungeons.DungeonEntryMessages;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public final class WarpCooldown {
    private static final long DURATION = 30_000_000_000L;

    private static long expiresAt;
    private static boolean running;
    private static boolean registered;

    private WarpCooldown() { }

    public static void register() {
        if (registered) return;
        registered = true;

        ClientReceiveMessageEvents.ALLOW_GAME.register(
                (message, overlay) -> {
                    if (!overlay) onChat(message.getString());
                    return true;
                }
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.getConnection() == null) running = false;
        });
    }

    private static void onChat(String message) {
        if (!WarpCooldownConfig.get().enabled || !isHypixel()) return;
        if (running && expiresAt - System.nanoTime() > 0) return;
        if (DungeonEntryMessages.matches(message)) start();
    }

    private static boolean isHypixel() {
        var server = Minecraft.getInstance().getCurrentServer();
        if (server == null) return false;

        String host = server.ip.strip()
                .toLowerCase(Locale.ROOT)
                .split(":", 2)[0];

        return host.equals("hypixel.net")
                || host.endsWith(".hypixel.net");
    }

    private static void start() {
        expiresAt = System.nanoTime() + DURATION;
        running = true;
    }

    private static void setEnabled(boolean enabled) {
        WarpCooldownConfig config = WarpCooldownConfig.get();
        config.enabled = enabled;

        if (!enabled) running = false;

        config.save();
    }

    public static void render(
            GuiGraphicsExtractor graphics,
            Minecraft client
    ) {
        WarpCooldownConfig config = WarpCooldownConfig.get();

        if (!running || !config.enabled || client.player == null
                || client.level == null
                || MinecraftGuiAccess.hudHidden(client)) return;

        long remaining = expiresAt - System.nanoTime();
        if (remaining <= 0) { running = false; return; }

        long seconds = (remaining + 999_999_999L) / 1_000_000_000L;
        String text = "Warp: " + seconds + "s";

        float scale = Math.clamp(config.scalePercent / 100f, 0.5f, 3f);

        int textWidth = (int) Math.ceil(client.font.width(text) * scale);
        int textHeight = (int) Math.ceil(client.font.lineHeight * scale);

        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();

        int x = Math.round(Math.max(0, screenWidth - textWidth)
                * Math.clamp(config.horizontal, 0, 100) / 100f);

        int y = Math.round(Math.max(0, screenHeight - textHeight)
                * Math.clamp(config.vertical, 0, 100) / 100f);

        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);

        graphics.text(
                client.font, text, 0, 0,
                0xFF000000 | config.textRgb & 0xFFFFFF,
                true
        );

        graphics.pose().popMatrix();
    }

    public static GuiModule module(Screen parent) {
        WarpCooldownConfig config = WarpCooldownConfig.get();

        GuiModule module = new GuiModule(
                "warp-cooldown",
                "Warp Cooldown",
                "Shows the countdown before starting another dungeon run.",
                "Dungeon",
                false,
                () -> config.enabled,
                WarpCooldown::setEnabled
        );

        module.add(percent(
                "horizontal", "Horizontal", 0, 100,
                () -> config.horizontal,
                value -> config.horizontal = value
        ));

        module.add(percent(
                "vertical", "Vertical", 0, 100,
                () -> config.vertical,
                value -> config.vertical = value
        ));

        module.add(percent(
                "scale", "Scale", 50, 300,
                () -> config.scalePercent,
                value -> config.scalePercent = value
        ));

        module.add(new GuiSetting.Color(
                "color", "Text color",
                () -> 0xFF000000 | config.textRgb & 0xFFFFFF,
                value -> {
                    config.textRgb = value & 0xFFFFFF;
                    config.save();
                }
        ).withPicker(() -> MinecraftGuiAccess.setScreen(
                Minecraft.getInstance(),
                new CpsColorPickerScreen(
                        parent,
                        "Warp Cooldown Color",
                        () -> config.textRgb,
                        value -> config.textRgb = value & 0xFFFFFF,
                        config::save
                )
        )));

        module.add(new GuiSetting.Action(
                "test", "Test timer", WarpCooldown::start
        ));

        return module;
    }

    private static GuiSetting.Number percent(
            String id,
            String label,
            int minimum,
            int maximum,
            IntSupplier getter,
            IntConsumer setter
    ) {
        return new GuiSetting.Number(
                id, label, minimum, maximum, true, "%",
                getter::getAsInt,
                value -> {
                    setter.accept((int) value);
                    WarpCooldownConfig.get().save();
                }
        );
    }
}
