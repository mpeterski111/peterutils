package com.peter.peterutils.f7.storm;

import com.peter.peterutils.ChatMessages;
import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsHudScreen;
import com.peter.peterutils.general.autoclicker.CpsHud;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.Locale;

/** Storm crush and death alerts adapted from Blade Addons (CC0 1.0). */
public final class StormAlerts {
    private static final Component CRUSH_MESSAGE = Component.empty()
        .append(Component.literal("!!!!!! ").withStyle(ChatFormatting.GOLD))
        .append(Component.literal("Storm Crushed"))
        .append(Component.literal(" !!!!").withStyle(ChatFormatting.GOLD));
    private static final Component DEATH_PREVIEW = Component.literal("33.45");
    private static ClientLevel level;
    private static boolean inStormPhase;
    private static boolean deathRecorded;
    private static int stormTicks;
    private static int crushTicks;
    private static long deathShownAt;
    private static String deathAlert;

    private StormAlerts() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(StormAlerts::syncLevel);
    }

    private static void syncLevel(Minecraft client) {
        if (client.level == level) return;
        level = client.level;
        inStormPhase = false;
        deathRecorded = false;
        stormTicks = crushTicks = 0;
        deathAlert = null;
    }

    public static void onServerTick() {
        syncLevel(Minecraft.getInstance());
        if (inStormPhase && !deathRecorded) stormTicks++;
        if (crushTicks > 0) crushTicks--;
    }

    public static void onChat(String message) {
        Minecraft client = Minecraft.getInstance();
        if (!client.isSameThread() || client.level == null) return;
        syncLevel(client);
        String text = message.replaceAll("(?i)\u00a7[0-9a-fk-or]", "").strip();
        if (text.equals("[BOSS] Storm: Pathetic Maxor, just like expected.")) {
            inStormPhase = true;
            deathRecorded = false;
            stormTicks = crushTicks = 0;
            deathAlert = null;
            return;
        }
        if (!inStormPhase) return;
        if (text.startsWith("[BOSS] Goldor:") || text.startsWith("[BOSS] Necron:")
            || text.equals("[BOSS] Storm: I should have known that I stood no chance.")) {
            inStormPhase = false;
            return;
        }
        StormConfig config = StormConfig.get();
        if (StormEnrageWarning.matches(text) && !deathRecorded) {
            deathRecorded = true;
            if (config.alertsEnabled && config.showDeath) {
                deathAlert = String.format(Locale.ROOT, "%.2f", stormTicks / 20.0);
                deathShownAt = System.nanoTime();
                if (client.player != null) client.player.sendSystemMessage(ChatMessages.grey("Storm died at: " + deathAlert + "s"));
            }
        } else if ((text.equals("[BOSS] Storm: Oof") || text.equals("[BOSS] Storm: Ouch, that hurt!"))
            && config.alertsEnabled && config.showCrush) {
            crushTicks = 20;
            if (client.player != null) client.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1f, 1f);
        }
    }

    public static void render(GuiGraphicsExtractor graphics, Minecraft client) {
        StormConfig config = StormConfig.get();
        if (!config.alertsEnabled || level != client.level || client.player == null
            || MinecraftGuiAccess.screen(client) instanceof PeterUtilsHudScreen || MinecraftGuiAccess.hudHidden(client)) return;
        if (config.showDeath && deathAlert != null && System.nanoTime() - deathShownAt < 2_000_000_000L) {
            Component text = Component.literal(deathAlert);
            draw(graphics, client.font, text, deathX(graphics.guiWidth(), width(client.font, text)), deathY(graphics.guiHeight()),
                config.alertsTextRgb);
        } else if (config.showCrush && crushTicks > 0) {
            draw(graphics, client.font, CRUSH_MESSAGE, hudX(graphics.guiWidth(), width(client.font, CRUSH_MESSAGE)),
                hudY(graphics.guiHeight()), config.crushTextRgb);
        }
    }

    public static Component preview() {
        return CRUSH_MESSAGE;
    }

    public static Component deathPreview() { return DEATH_PREVIEW; }

    public static void draw(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int rgb) {
        StormTimer.draw(graphics, font, text, x, y, scale(), rgb);
    }

    public static float scale() { return Math.clamp(StormConfig.get().alertsHudScale, 0.5f, 3f); }
    public static int width(Font font, Component text) { return (int) Math.ceil((font.width(text) + 6) * scale()); }
    public static int height() { return (int) Math.ceil(CpsHud.height() * scale()); }

    public static int hudX(int screenWidth, int textWidth) {
        StormConfig config = StormConfig.get();
        return CpsHud.clampX(config.alertsCentered ? (screenWidth - textWidth) / 2 : config.alertsHudX, screenWidth, textWidth);
    }

    public static int hudY(int screenHeight) {
        StormConfig config = StormConfig.get();
        return CpsHud.clampY(config.alertsCentered ? (screenHeight - height()) / 2 : config.alertsHudY, screenHeight, height());
    }

    public static int deathX(int screenWidth, int textWidth) {
        int x = StormConfig.get().deathHudX;
        return CpsHud.clampX(x < 0 ? (screenWidth - textWidth) / 2 : x, screenWidth, textWidth);
    }

    public static int deathY(int screenHeight) {
        int y = StormConfig.get().deathHudY;
        return CpsHud.clampY(y < 0 ? (screenHeight - height()) / 2 : y, screenHeight, height());
    }
}
