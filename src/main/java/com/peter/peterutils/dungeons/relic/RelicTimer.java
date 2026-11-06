package com.peter.peterutils.dungeons.relic;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsHudScreen;
import com.peter.peterutils.general.autoclicker.CpsHud;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SoundInstance;

import java.util.Locale;
import java.util.regex.Pattern;

public final class RelicTimer {
    private static final int RELIC_SPAWN_TICKS = 42;
    private static final Pattern PICKUP = Pattern.compile(
        ".+ picked the Corrupted (?:Red|Blue|Green|Orange|Purple) Relic!"
    );

    private static int ticksRemaining;
    private static boolean active;
    private static ClientLevel level;

    private RelicTimer() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level != level) {
                level = client.level;
                stop();
            }
        });
    }

    public static void onChat(String message) {
        Minecraft client = Minecraft.getInstance();
        if (!client.isSameThread()) return;

        String text = message.replaceAll("\u00a7[0-9a-fk-orA-FK-OR]", "").trim();
        if (text.equals("[BOSS] Necron: Let's make some space!")) {
            level = client.level;
            ticksRemaining = RELIC_SPAWN_TICKS;
            active = true;
        } else if (PICKUP.matcher(text).matches()) {
            stop();
        }
    }

    /** Retained for the existing sound hook; server ticks now provide the accurate clock. */
    public static void onSound(SoundInstance sound) {
    }

    public static void onServerTick() {
        if (!active) return;
        if (ticksRemaining > 0) ticksRemaining--;
        if (ticksRemaining <= 0) stop();
    }

    public static void render(GuiGraphicsExtractor graphics, Minecraft client) {
        if (!RelicConfig.get().timerEnabled || !active || client.player == null || MinecraftGuiAccess.hudHidden(client)
            || MinecraftGuiAccess.screen(client) instanceof PeterUtilsHudScreen) return;

        double remaining = ticksRemaining / 20.0;
        String text = String.format(Locale.ROOT, "Relics in: %.1fs", remaining);
        Font font = client.font;
        draw(graphics, font, text, hudX(client.getWindow().getGuiScaledWidth(), width(font, text)),
            hudY(client.getWindow().getGuiScaledHeight()));
    }

    public static void draw(GuiGraphicsExtractor graphics, Font font, String text, int x, int y) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale(), scale());
        int rawWidth = font.width(text);
        if (!RelicConfig.get().timerTransparentBackground) {
            graphics.fill(0, 0, rawWidth + 6, font.lineHeight + 6, 0xB0101010);
        }
        graphics.text(font, text, 3, 3, 0xFF000000 | (RelicConfig.get().timerTextRgb & 0xFFFFFF), true);
        graphics.pose().popMatrix();
    }

    public static float scale() { return Math.max(0.5f, Math.min(3f, RelicConfig.get().timerScale)); }
    public static int width(Font font, String text) { return (int) Math.ceil((font.width(text) + 6) * scale()); }
    public static int height(Font font) { return (int) Math.ceil((font.lineHeight + 6) * scale()); }
    public static int hudX(int screenWidth, int width) {
        int configured = RelicConfig.get().timerX;
        return CpsHud.clampX(configured < 0 ? (screenWidth - width) / 2 : configured, screenWidth, width);
    }
    public static int hudY(int screenHeight) {
        return CpsHud.clampY(RelicConfig.get().timerY, screenHeight, height(Minecraft.getInstance().font));
    }

    private static void stop() {
        active = false;
        ticksRemaining = 0;
    }
}
