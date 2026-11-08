package com.peter.peterutils.f7.storm;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsHudScreen;
import com.peter.peterutils.general.autoclicker.CpsHud;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import java.util.Locale;

public final class StormTimer {
    private static long startedAt;
    private static long finishedAt;
    private static ClientLevel level;

    private StormTimer() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level != level) {
                level = client.level;
                startedAt = finishedAt = 0;
            }
        });
    }

    /** Called before client chat filters, just like AutoSS. */
    public static void onChat(String message) {
            Minecraft client = Minecraft.getInstance();
            // Vanilla dispatches the packet again on the client thread after the HEAD hook.
            if (!client.isSameThread()) return;
            String text = message.replaceAll("\u00a7[0-9a-fk-orA-FK-OR]", "").trim();
            if (text.equals("[BOSS] Storm: Pathetic Maxor, just like expected.")) {
                level = Minecraft.getInstance().level;
                startedAt = System.nanoTime();
                finishedAt = 0;
            } else if (text.equals("[BOSS] Storm: At least my son died by your hands.")
                && startedAt != 0 && finishedAt == 0) {
                finishedAt = System.nanoTime();
            }
    }

    public static void render(GuiGraphicsExtractor graphics, Minecraft client) {
        if (!isVisible(client) || client.player == null
            || MinecraftGuiAccess.screen(client) instanceof PeterUtilsHudScreen || MinecraftGuiAccess.hudHidden(client)) return;
        String text = formatTime(
            ((finishedAt == 0 ? System.nanoTime() : finishedAt) - startedAt) / 1_000_000_000.0);
        draw(graphics, client.font, text,
            hudX(client.getWindow().getGuiScaledWidth(), width(client.font, text)),
            hudY(client.getWindow().getGuiScaledHeight()));
    }

    private static boolean isVisible(Minecraft client) {
        return StormConfig.get().enabled && level == client.level && startedAt != 0 && finishedAt == 0;
    }

    public static int hudX(int screenWidth, int textWidth) {
        StormConfig config = StormConfig.get();
        return CpsHud.clampX(config.centerScreen ? (screenWidth - textWidth) / 2 : config.hudX, screenWidth, textWidth);
    }

    public static int hudY(int screenHeight) {
        StormConfig config = StormConfig.get();
        return CpsHud.clampY(config.centerScreen ? (screenHeight - height()) / 2 : config.hudY, screenHeight, height());
    }

    public static void draw(GuiGraphicsExtractor graphics, Font font, String text, int x, int y) {
        draw(graphics, font, Component.literal(text), x, y, scale(), StormConfig.get().textRgb);
    }

    static void draw(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, float scale, int rgb) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        if (!StormConfig.get().transparentBackground) {
            graphics.fill(0, 0, font.width(text) + 6, CpsHud.height(), 0xB0101010);
        }
        graphics.text(font, text, 3, 3, 0xFF000000 | (rgb & 0xFFFFFF), true);
        graphics.pose().popMatrix();
    }

    public static float scale() { return Math.max(0.5f, Math.min(3f, StormConfig.get().hudScale)); }
    public static int width(Font font, String text) { return (int) Math.ceil(CpsHud.width(font, text) * scale()); }
    public static int height() { return (int) Math.ceil(CpsHud.height() * scale()); }

    public static String formatTime(double seconds) {
        return String.format(Locale.ROOT, StormConfig.get().hideLabel ? "%.2fs" : "Storm: %.2fs", seconds);
    }
}
