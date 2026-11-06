package com.peter.peterutils.f7.termreminder;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsHudScreen;
import com.peter.peterutils.general.autoclicker.CpsHud;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Font;

public final class TermReminder {
    private static ClientLevel level;
    private static boolean entered;
    private static boolean finished;
    private static String text = "";
    private static long until;

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> syncLevel(client));
    }

    private static void syncLevel(Minecraft client) {
        if (level != client.level) {
            level = client.level;
            entered = finished = false;
            until = 0;
        }
    }

    public static void onChat(String message) {
        Minecraft client = Minecraft.getInstance();
        if (!client.isSameThread() || client.level == null) return;
        syncLevel(client);
        String plain = message.replaceAll("(?i)\\u00a7.", "").trim();
        if (!entered && plain.startsWith("[BOSS] Maxor:")) {
            entered = true;
            show("Duplex Term");
        } else if (!finished && (plain.startsWith("[BOSS] The Wither King:")
            || plain.startsWith("[BOSS] Wither King:"))
            && plain.contains("Incredible. You did what I couldn't do myself.")) {
            finished = true;
            show("SE Term");
        }
    }

    private static void show(String value) {
        if (!TermReminderConfig.get().enabled) return;
        text = value;
        until = System.nanoTime() + 3_000_000_000L;
    }

    public static int x(int screenWidth, int textWidth) {
        int x = TermReminderConfig.get().hudX;
        return CpsHud.clampX(TermReminderConfig.get().centered || x < 0 ? (screenWidth - textWidth) / 2 : x, screenWidth, textWidth);
    }

    public static int y(int screenHeight) {
        int y = TermReminderConfig.get().hudY;
        return Math.max(0, Math.min(TermReminderConfig.get().centered || y < 0 ? (screenHeight - height()) / 2 : y,
            Math.max(0, screenHeight - height())));
    }

    public static void render(GuiGraphicsExtractor graphics, Minecraft client) {
        if (!TermReminderConfig.get().enabled || client.player == null || MinecraftGuiAccess.hudHidden(client)
            || MinecraftGuiAccess.screen(client) instanceof PeterUtilsHudScreen || System.nanoTime() >= until) return;
        draw(graphics, client.font, text, x(client.getWindow().getGuiScaledWidth(), width(client.font, text)),
            y(client.getWindow().getGuiScaledHeight()));
    }

    public static void draw(GuiGraphicsExtractor graphics, Font font, String value, int x, int y) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale(), scale());
        graphics.text(font, styled(value), 3, 3, 0xFF000000 | (TermReminderConfig.get().textRgb & 0xFFFFFF), true);
        graphics.pose().popMatrix();
    }

    private static net.minecraft.network.chat.Component styled(String value) {
        return net.minecraft.network.chat.Component.literal(value).withStyle(net.minecraft.ChatFormatting.BOLD);
    }
    public static float scale() { return Math.max(0.5f, Math.min(3f, TermReminderConfig.get().scale)); }
    public static int width(Font font, String value) { return (int) Math.ceil((font.width(styled(value)) + 6) * scale()); }
    public static int height() { return (int) Math.ceil(13 * scale()); }
}
