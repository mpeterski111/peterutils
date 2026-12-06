package com.peter.peterutils.f7.dragons;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.List;

/** Exercise the real Minecraft packet fields on every supported build target. */
public final class DragonPacketChecks {
    public static void main(String[] args) {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var clock = new DragonSpawnClock();
        var cue = particle(true, 27, 0, 20);
        check(DragonPacketTiming.isSpawnCue(cue), "accept actual Noamm flame cue");
        DragonPacketTiming.cue(clock, cue);
        var serverClock = new DragonServerClock();
        long now = 1_000_000_000L;
        for (int i = 0; i < 20; i++) {
            int ticks = DragonPacketTiming.observe(serverClock, new ClientboundPingPacket(i + 1), now);
            for (int tick = 0; tick < ticks; tick++) clock.tick();
            DragonPacketTiming.cue(clock, cue);
            now += 50_000_000L;
        }
        check(clock.remaining(DragonSpawnClock.Dragon.RED) == 80, "real pings advance once; repeated real particles do not restart");
        check(DragonPacketTiming.observe(serverClock, new ClientboundPingPacket(0), now) == 0, "zero-id pings do not advance authoritative clock");
        check(!DragonPacketTiming.isSpawnCue(particle(false, 27, 0, 20)), "limiter override required");
        check(!DragonPacketTiming.isSpawnCue(particle(true, 27.5, 0, 20)), "integer coordinates required");
        check(!DragonPacketTiming.isSpawnCue(particle(true, 27, 1, 20)), "zero speed required");
        check(!DragonPacketTiming.isSpawnCue(particle(true, 27, 0, 19)), "exact particle count required");
        var team = new PlayerTeam(new Scoreboard(), "dragon-location-check");
        team.setPlayerPrefix(Component.literal("The Catacombs "));
        team.setPlayerSuffix(Component.literal("(M7)"));
        var packet = ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(team, true);
        check(DragonPacketTiming.teamText(packet.getParameters().orElseThrow()).equals("The Catacombs (M7)"),
            "real team prefix/suffix location works across record/accessor changes");
        checkHealth();
        System.out.println("Dragon Minecraft packet and health checks passed.");
    }

    private static ClientboundLevelParticlesPacket particle(boolean override, double x, float speed, int count) {
        return new ClientboundLevelParticlesPacket(ParticleTypes.FLAME, override, false, x, 19, 59, 2, 3, 2, speed, count);
    }

    private static void checkHealth() {
        var health = new DragonHealthValues();
        health.spawned(42);
        check(health.get(42) == 1_000_000_000f, "Noamm initial dragon health");
        health.update(healthPacket(42, 9, 557_400_000f));
        health.loaded(42, 200f);
        check(health.get(42) == 557_400_000f, "entity load never replaces health received before loading");
        health.update(healthPacket(42, 8, 10f));
        check(health.get(42) == 557_400_000f, "unrelated float metadata does not change health");
        health.update(healthPacket(99, 9, 10f));
        check(health.get(99) == 0f, "other entities are not tracked as dragons");
        health.loaded(42, 200f);
        check(health.get(42) == 557_400_000f, "reloaded dragons retain Noamm health data");
        health.spawned(42);
        check(health.get(42) == 557_400_000f, "reload spawn packets retain the health of an alive dragon");
        check(DragonHealth.formatHealth(health.get(42)).equals("557m"), "Noamm million health format");
        check(DragonHealth.healthColor(health.get(42)) == 0xFFFFFF55, "Noamm yellow health tier");
        check(DragonHealth.formatHealth(1_000_000_000f).equals("1b"), "Noamm billion format");
        health.update(healthPacket(42, 9, Float.NaN));
        check(health.get(42) == 557_400_000f, "invalid metadata cannot hide the label");
        health.update(healthPacket(42, 9, 0f));
        check(health.get(42) == 0f, "dead dragons stop displaying health");
        health.spawned(42);
        check(health.get(42) == 1_000_000_000f, "a fresh spawn resets reused entity IDs");
        health.loaded(100, 250_000_000f);
        check(health.get(100) == 250_000_000f, "already-loaded dragons recover without a spawn packet");
        health.clear();
        check(health.get(42) == 0f && health.get(100) == 0f, "world changes clear old dragon health");
    }

    private static ClientboundSetEntityDataPacket healthPacket(int id, int slot, float health) {
        return new ClientboundSetEntityDataPacket(id,
            List.of(new SynchedEntityData.DataValue<>(slot, EntityDataSerializers.FLOAT, health)));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
