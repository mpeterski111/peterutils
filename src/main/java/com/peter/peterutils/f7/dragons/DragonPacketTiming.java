package com.peter.peterutils.f7.dragons;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.Connection;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.game.*;
import net.minecraft.network.protocol.ping.ClientboundPongResponsePacket;

import java.lang.reflect.Field;

/** Packet field names are shared across the accessor changes in 26.3. */
public final class DragonPacketTiming {
    private static final Field GAME_TIME = field(ClientboundSetTimePacket.class, "gameTime");
    private static final Field[] SPEED = speedFields();
    private static final Field TEAM_PREFIX = field(ClientboundSetPlayerTeamPacket.Parameters.class, "playerPrefix");
    private static final Field TEAM_SUFFIX = field(ClientboundSetPlayerTeamPacket.Parameters.class, "playerSuffix");
    private static final Field PARTICLE = particleField("particle"), COUNT = particleField("count"),
        X = particleField("x"), Y = particleField("y"), Z = particleField("z"),
        X_DIST = particleField("xDist"), Y_DIST = particleField("yDist"), Z_DIST = particleField("zDist"),
        OVERRIDE_LIMITER = particleField("overrideLimiter");

    private final DragonServerClock clock = new DragonServerClock();

    public DragonPacketTiming() { }

    public void received(Connection connection, Packet<?> packet, long now) {
        // Login/respawn and all bursts are observed on this connection's network thread.
        int ticks = observe(clock, packet, now);
        if (ticks <= 0) return;
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            if (client.getConnection() != null && client.getConnection().getConnection() == connection) {
                DragonTimers.onServerTicks(client, ticks);
            }
        });
    }

    static int observe(DragonServerClock clock, Packet<?> packet, long now) {
        if (packet instanceof ClientboundKeepAlivePacket || packet instanceof ClientboundSystemChatPacket
            || packet instanceof ClientboundPongResponsePacket) return 0;
        if (packet instanceof ClientboundLoginPacket || packet instanceof ClientboundRespawnPacket) {
            clock.resetWorld();
            return 0;
        }
        if (packet instanceof ClientboundPingPacket ping && ping.getId() != 0) return clock.ping();
        try {
            return clock.packet(now, packet instanceof ClientboundSetTimePacket ? GAME_TIME.getLong(packet) : null);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot read server game time", e);
        }
    }

    static boolean hasNoSpeed(ClientboundLevelParticlesPacket packet) {
        try {
            for (Field speed : SPEED) if (speed.getFloat(packet) != 0) return false;
            return true;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot read particle speed", e);
        }
    }

    static String teamText(ClientboundSetPlayerTeamPacket.Parameters parameters) {
        try {
            return ((Component) TEAM_PREFIX.get(parameters)).getString() + ((Component) TEAM_SUFFIX.get(parameters)).getString();
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot read team location", e);
        }
    }

    static boolean isSpawnCue(ClientboundLevelParticlesPacket packet) {
        try {
            return ((ParticleOptions) PARTICLE.get(packet)).getType() == ParticleTypes.FLAME
                && X.getDouble(packet) % 1 == 0 && Z.getDouble(packet) % 1 == 0
                && COUNT.getInt(packet) == 20 && Y.getDouble(packet) == 19
                && hasNoSpeed(packet) && OVERRIDE_LIMITER.getBoolean(packet)
                && X_DIST.getFloat(packet) == 2 && Y_DIST.getFloat(packet) == 3 && Z_DIST.getFloat(packet) == 2;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot read dragon particle cue", e);
        }
    }

    static void cue(DragonSpawnClock clock, ClientboundLevelParticlesPacket packet) {
        if (!isSpawnCue(packet)) return;
        try {
            clock.cueAt(X.getDouble(packet), Z.getDouble(packet));
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot read dragon particle position", e);
        }
    }

    private static Field particleField(String name) { return field(ClientboundLevelParticlesPacket.class, name); }

    private static Field[] speedFields() {
        try {
            ClientboundLevelParticlesPacket.class.getDeclaredField("maxSpeed");
            return new Field[]{field(ClientboundLevelParticlesPacket.class, "maxSpeed")};
        } catch (NoSuchFieldException ignored) {
            return new Field[]{field(ClientboundLevelParticlesPacket.class, "xMaxSpeed"),
                field(ClientboundLevelParticlesPacket.class, "yMaxSpeed"),
                field(ClientboundLevelParticlesPacket.class, "zMaxSpeed")};
        }
    }

    private static Field field(Class<?> type, String name) {
        try {
            Field field = type.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }
}
