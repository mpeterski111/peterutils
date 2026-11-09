package com.peter.peterutils.f7.dragons;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsClient;
import com.peter.peterutils.PeterUtilsHudScreen;
import com.peter.peterutils.f7.dragons.DragonSpawnClock.Dragon;
import com.peter.peterutils.mixin.f7.dragons.DragonParticleAccessor;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

import java.util.Locale;

public final class DragonTimers {
    private static final DragonSpawnClock CLOCK = new DragonSpawnClock();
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
            if (dragon != null) CLOCK.spawned(dragon);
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
        CLOCK.cue(dragon, Math.clamp(config.spawnTicks, 1, 200));
    }

    public static void onServerTick() {
        syncLevel(Minecraft.getInstance());
        CLOCK.tick();
    }

    public static void render(GuiGraphicsExtractor graphics, Minecraft client) {
        DragonTimerConfig config = DragonTimerConfig.get();
        if (!config.enabled || client.level != level || client.player == null || MinecraftGuiAccess.hudHidden(client)
            || MinecraftGuiAccess.screen(client) instanceof PeterUtilsHudScreen) return;

        int rowHeight = client.font.lineHeight + 6;
        Dragon[] dragons = Dragon.values();
        int width = client.font.width("Orange Dragon: 10.00s") + 6;
        int x = Math.max(0, graphics.guiWidth() - width) * Math.clamp(config.xPercent, 0, 100) / 100;
        int y = Math.max(0, graphics.guiHeight() - rowHeight * dragons.length) * Math.clamp(config.yPercent, 0, 100) / 100;
        for (Dragon dragon : dragons) {
            int remaining = CLOCK.remaining(dragon);
            if (remaining == 0) continue;
            String text = String.format(Locale.ROOT, "%s Dragon: %.2fs", dragon.label, remaining / 20.0);
            graphics.fill(x, y, x + width, y + rowHeight, 0xB0101010);
            graphics.text(client.font, text, x + 3, y + 3, dragon.color, true);
            y += rowHeight;
        }
    }
}
