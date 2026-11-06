package com.peter.peterutils.f7.storm;

import com.peter.peterutils.ChatMessages;
import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsHudScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvents;

import java.util.Locale;
import java.util.regex.Pattern;

/** Storm crush and death alerts adapted from Blade Addons (CC0 1.0). */
public final class StormAlerts {
    private static final String CRUSH_MESSAGE = "Storm crushed!";
    private static final Pattern ENRAGE_WARNING = Pattern.compile("^(?:⚠\\uFE0F?\\s*)?Storm is enraged!(?:\\s*⚠\\uFE0F?)?$");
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
        if (isEnrageWarning(text) && !deathRecorded) {
            deathRecorded = true;
            if (config.alertsEnabled && config.showDeath) {
                deathAlert = deathMessage(stormTicks / 20.0);
                deathShownAt = System.nanoTime();
                if (client.player != null) client.player.sendSystemMessage(ChatMessages.grey(deathAlert));
            }
        } else if ((text.equals("[BOSS] Storm: Oof") || text.equals("[BOSS] Storm: Ouch, that hurt!"))
            && config.alertsEnabled && config.showCrush) {
            crushTicks = 20;
            if (client.player != null) client.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1f, 1f);
        }
    }

    public static boolean isEnrageWarning(String text) {
        return ENRAGE_WARNING.matcher(text.replaceAll("(?i)\u00a7[0-9a-fk-or]", "").strip()).matches();
    }

    public static void render(GuiGraphicsExtractor graphics, Minecraft client) {
        StormConfig config = StormConfig.get();
        if (!config.alertsEnabled || level != client.level || client.player == null
            || MinecraftGuiAccess.screen(client) instanceof PeterUtilsHudScreen || MinecraftGuiAccess.hudHidden(client)) return;
        String text;
        if (config.showDeath && deathAlert != null && System.nanoTime() - deathShownAt < 2_000_000_000L) {
            text = deathAlert;
        } else if (config.showCrush && crushTicks > 0) {
            text = CRUSH_MESSAGE;
        } else {
            return;
        }
        int height = graphics.guiHeight();
        int y = StormTimer.hudY(height);
        if (StormTimer.isVisible(client)) {
            int offset = StormTimer.height() + 2;
            y = y + offset + StormTimer.height() <= height ? y + offset : Math.max(0, y - offset);
        }
        StormTimer.draw(graphics, client.font, text,
            StormTimer.hudX(graphics.guiWidth(), StormTimer.width(client.font, text)), y);
    }

    private static String deathMessage(double seconds) {
        return String.format(Locale.ROOT, "Storm died at: %.2fs", seconds);
    }
}
