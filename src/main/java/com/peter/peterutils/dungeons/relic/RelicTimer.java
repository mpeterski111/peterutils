package com.peter.peterutils.dungeons.relic;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsClient;
import com.peter.peterutils.PeterUtilsHudScreen;
import com.peter.peterutils.general.autoclicker.CpsHud;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;

import java.util.Locale;
import java.util.regex.Pattern;

public final class RelicTimer {
    private static final RelicSpawnClock CLOCK = new RelicSpawnClock();
    private static final Pattern PICKUP = Pattern.compile(
        ".+ picked the Corrupted (?:Red|Blue|Green|Orange|Purple) Relic!"
    );

    private static boolean necronPhase;
    private static ClientLevel level;

    private RelicTimer() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            syncLevel(client);
            if (!CLOCK.visible() || client.level == null) return;
            for (var entity : client.level.entitiesForRendering()) {
                if (!(entity instanceof ArmorStand stand) || !stand.isAlive()) continue;
                String name = stand.getItemBySlot(EquipmentSlot.HEAD).getHoverName().getString();
                if (name.contains("Corrupted ") && name.endsWith(" Relic")) {
                    CLOCK.spawned();
                    return;
                }
            }
        });
    }

    private static void syncLevel(Minecraft client) {
        if (client.level == level) return;
        level = client.level;
        necronPhase = false;
        CLOCK.reset();
    }

    public static void onChat(Minecraft client, String message) {
        if (!message.contains("Necron") && !message.contains("Relic")) return;
        syncLevel(client);
        String text = message.replaceAll("\u00a7[0-9a-fk-orA-FK-OR]", "").trim();
        if (text.startsWith("[BOSS] Necron:")) {
            necronPhase = true;
        } else if (PICKUP.matcher(text).matches()) {
            CLOCK.spawned();
        }
    }

    public static void onSound(Minecraft client, ClientboundSoundPacket sound) {
        if (sound.getVolume() != 15f || sound.getPitch() != 1f
            || !SoundEvents.WITHER_HURT.location().equals(sound.getSound().value().location())) return;
        syncLevel(client);
        if (!RelicConfig.get().timerEnabled || !necronPhase || !PeterUtilsClient.isMasterSeven(client)) return;
        // The death cue is earlier than the old dialogue trigger.
        CLOCK.start(Math.clamp(RelicConfig.get().spawnTicks, 1, 200), System.nanoTime());
    }

    public static void onServerTick() {
        CLOCK.tick(System.nanoTime());
    }

    public static void render(GuiGraphicsExtractor graphics, Minecraft client) {
        if (!RelicConfig.get().timerEnabled || !CLOCK.visible() || level != client.level || client.player == null || MinecraftGuiAccess.hudHidden(client)
            || MinecraftGuiAccess.screen(client) instanceof PeterUtilsHudScreen) return;

        int remaining = CLOCK.remaining();
        String text;
        if (remaining <= 0) {
            text = "Waiting for relics";
        } else if (RelicConfig.get().showMilliseconds) {
            text = CLOCK.remainingMillis(System.nanoTime()) + "ms";
        } else {
            text = String.format(Locale.ROOT, "Relics in: %.2fs", remaining / 20.0);
        }
        Font font = client.font;
        draw(graphics, font, text, hudX(client.getWindow().getGuiScaledWidth(), width(font, text)),
            hudY(client.getWindow().getGuiScaledHeight()));
    }

    public static String preview() {
        return RelicConfig.get().showMilliseconds ? "253ms" : "Relics in: 3.5s";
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

}
