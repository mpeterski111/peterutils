package com.peter.peterutils.f7.storm;

import com.peter.peterutils.ChatMessages;
import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsHudScreen;
import com.peter.peterutils.general.autoclicker.CpsHud;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvents;

import java.util.Locale;

/** Storm crush and death alerts adapted from Blade Addons (CC0 1.0). */
public final class StormAlerts {
    private static final String CRUSH_MESSAGE = "Storm crushed!";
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
        if (text.equals("⚠ Storm is enraged! ⚠") && !deathRecorded) {
            deathRecorded = true;
            if (config.enabled && config.showDeath) {
                deathAlert = deathMessage(stormTicks / 20.0);
                deathShownAt = System.nanoTime();
                if (client.player != null) client.player.sendSystemMessage(ChatMessages.grey(deathAlert));
            }
        } else if ((text.equals("[BOSS] Storm: Oof") || text.equals("[BOSS] Storm: Ouch, that hurt!"))
            && config.enabled && config.showCrush) {
            crushTicks = 20;
            if (client.player != null) client.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1f, 1f);
        }
    }

    public static void render(GuiGraphicsExtractor graphics, Minecraft client) {
        StormConfig config = StormConfig.get();
        if (!config.enabled || level != client.level || client.player == null
            || MinecraftGuiAccess.screen(client) instanceof PeterUtilsHudScreen || MinecraftGuiAccess.hudHidden(client)) return;
        String text;
        if (config.showDeath && deathAlert != null && System.nanoTime() - deathShownAt < 2_000_000_000L) {
            text = deathAlert;
        } else if (config.showCrush && crushTicks > 0) {
            text = CRUSH_MESSAGE;
        } else {
            return;
        }
        draw(graphics, client.font, text,
            hudX(graphics.guiWidth(), width(client.font, text)), hudY(graphics.guiHeight()));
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
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale(), scale());
        x = 0;
        y = 0;
        if (!StormConfig.get().transparentBackground) {
            graphics.fill(x, y, x + CpsHud.width(font, text), y + CpsHud.height(), 0xB0101010);
        }
        graphics.text(font, text, x + 3, y + 3, 0xFF000000 | (StormConfig.get().textRgb & 0xFFFFFF), true);
        graphics.pose().popMatrix();
    }

    public static float scale() { return Math.max(0.5f, Math.min(3f, StormConfig.get().hudScale)); }
    public static int width(Font font, String text) { return (int) Math.ceil(CpsHud.width(font, text) * scale()); }
    public static int height() { return (int) Math.ceil(CpsHud.height() * scale()); }

    public static String deathMessage(double seconds) {
        return String.format(Locale.ROOT, "Storm died at: %.2fs", seconds);
    }
}
