package com.peter.peterutils.f7.dragons;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsClient;
import com.peter.peterutils.PeterUtilsHudScreen;
import com.peter.peterutils.f7.dragons.DragonSpawnClock.Dragon;
import com.peter.peterutils.general.autoclicker.CpsHud;
import com.peter.peterutils.mixin.f7.dragons.DragonParticleAccessor;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

import java.util.Locale;

public final class DragonTimers {
    private static final DragonSpawnClock CLOCK = new DragonSpawnClock();
    private static final Dragon[] DRAGONS = Dragon.values();
    private static final String SPAWNING = "Spawning";
    private static ClientLevel level;

    private DragonTimers() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(DragonTimers::syncLevel);
        ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (!(entity instanceof EnderDragon) || entity.getY() > 35) return;
            Minecraft client = Minecraft.getInstance();
            if (client.level != world || !PeterUtilsClient.isMasterSeven(client)) return;
            syncLevel(client);
            Dragon dragon = Dragon.fromSpawn(entity.getX(), entity.getZ());
            if (dragon == null) return;
            int observedTicks = CLOCK.spawned(dragon);
            DragonTimerConfig config = DragonTimerConfig.get();
            if (!config.enabled || observedTicks < 0) return;
            PeterUtilsClient.LOGGER.info("M7 {} dragon spawned {} server ticks after its flame cue", dragon.label, observedTicks);
            if (config.spawnTicks != DragonTimerConfig.DEFAULT_SPAWN_TICKS) return;
            int stableTicks = CLOCK.stableDuration(dragon, observedTicks);
            if (stableTicks > 0 && stableTicks != configuredTicks(config, dragon)) {
                config.calibratedTicks.put(dragon.name(), stableTicks);
                config.save();
            }
        });
    }

    private static void syncLevel(Minecraft client) {
        if (client.level == level) return;
        level = client.level;
        CLOCK.reset();
    }

    public static void onParticle(Minecraft client, ClientboundLevelParticlesPacket packet) {
        DragonTimerConfig config = DragonTimerConfig.get();
        if (!config.enabled || client.player == null || client.player.getY() >= 45
            || !PeterUtilsClient.isMasterSeven(client)) return;
        DragonParticleAccessor particle = (DragonParticleAccessor) (Object) packet;
        if (particle.peterutils$y() != 19 || particle.peterutils$count() != 20
            || particle.peterutils$particle().getType() != ParticleTypes.FLAME
            || particle.peterutils$xDist() != 2 || particle.peterutils$yDist() != 3 || particle.peterutils$zDist() != 2) return;
        Dragon dragon = Dragon.fromCue(particle.peterutils$x(), particle.peterutils$z());
        if (dragon == null) return;
        syncLevel(client);
        CLOCK.cue(dragon, configuredTicks(config, dragon), System.nanoTime());
    }

    private static int configuredTicks(DragonTimerConfig config, Dragon dragon) {
        int ticks = config.spawnTicks;
        if (ticks == DragonTimerConfig.DEFAULT_SPAWN_TICKS) {
            Integer calibrated = config.calibratedTicks.get(dragon.name());
            if (calibrated != null) ticks = calibrated;
        }
        return Math.clamp(ticks, 1, 200);
    }

    public static void onServerTick() {
        syncLevel(Minecraft.getInstance());
        CLOCK.tick(System.nanoTime());
    }

    public static void render(GuiGraphicsExtractor graphics, Minecraft client) {
        DragonTimerConfig config = DragonTimerConfig.get();
        if (!config.enabled || client.level != level || client.player == null || MinecraftGuiAccess.hudHidden(client)
            || MinecraftGuiAccess.screen(client) instanceof PeterUtilsHudScreen) return;

        Font font = client.font;
        draw(graphics, font, hudX(graphics.guiWidth(), font), hudY(graphics.guiHeight(), font), false);
    }

    public static float scale() { return Math.clamp(DragonTimerConfig.get().hudScale, 0.5f, 3f); }

    private static int rowWidth(Font font) {
        String longestCountdown = DragonTimerConfig.get().showMilliseconds ? "10000ms" : "10.00s";
        return Math.max(font.width(longestCountdown), font.width(SPAWNING)) + 6;
    }
    private static int rowHeight(Font font) { return font.lineHeight + 6; }

    public static int width(Font font) { return (int) Math.ceil(rowWidth(font) * scale()); }
    public static int height(Font font) { return (int) Math.ceil(rowHeight(font) * DRAGONS.length * scale()); }

    public static int hudX(int screenWidth, Font font) {
        DragonTimerConfig config = DragonTimerConfig.get();
        int width = width(font);
        if (config.hudX >= 0) return CpsHud.clampX(config.hudX, screenWidth, width);
        return Math.max(0, screenWidth - width) * Math.clamp(config.xPercent, 0, 100) / 100;
    }

    public static int hudY(int screenHeight, Font font) {
        DragonTimerConfig config = DragonTimerConfig.get();
        int height = height(font);
        if (config.hudY >= 0) return CpsHud.clampY(config.hudY, screenHeight, height);
        return Math.max(0, screenHeight - height) * Math.clamp(config.yPercent, 0, 100) / 100;
    }

    public static void draw(GuiGraphicsExtractor graphics, Font font, int x, int y, boolean preview) {
        int width = rowWidth(font);
        int rowHeight = rowHeight(font);
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale(), scale());
        boolean showMilliseconds = DragonTimerConfig.get().showMilliseconds;
        long nowNanos = System.nanoTime();
        int rowY = 0;
        for (Dragon dragon : DRAGONS) {
            int remaining = preview ? 80 - 10 * dragon.ordinal() : CLOCK.remaining(dragon);
            if (remaining == 0 && !CLOCK.awaitingSpawn(dragon)) continue;
            String text;
            if (remaining == 0) {
                text = SPAWNING;
            } else if (showMilliseconds) {
                int milliseconds = preview ? remaining * 50 : CLOCK.remainingMillis(dragon, nowNanos);
                text = milliseconds + "ms";
            } else {
                text = String.format(Locale.ROOT, "%.2fs", remaining / 20.0);
            }
            graphics.fill(0, rowY, width, rowY + rowHeight, 0xB0101010);
            graphics.text(font, text, 3, rowY + 3, dragon.color, true);
            rowY += rowHeight;
        }
        graphics.pose().popMatrix();
    }
}
