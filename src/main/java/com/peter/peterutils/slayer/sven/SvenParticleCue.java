package com.peter.peterutils.slayer.sven;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;

import java.lang.reflect.Field;

/** These packet fields stay stable when their accessors change in 26.3. */
final class SvenParticleCue {
    private static final Field PARTICLE = field("particle"), COUNT = field("count"),
        X = field("x"), Y = field("y"), Z = field("z");

    private SvenParticleCue() { }

    static SvenTargetTracker.Point read(ClientboundLevelParticlesPacket packet) {
        try {
            if (((ParticleOptions) PARTICLE.get(packet)).getType() != ParticleTypes.SOUL || COUNT.getInt(packet) != 2) return null;
            return new SvenTargetTracker.Point(X.getDouble(packet), Y.getDouble(packet), Z.getDouble(packet));
        } catch (IllegalAccessException error) { throw new IllegalStateException("Cannot read Sven soul particles", error); }
    }

    private static Field field(String name) {
        try {
            Field field = ClientboundLevelParticlesPacket.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException error) { throw new ExceptionInInitializerError(error); }
    }
}
