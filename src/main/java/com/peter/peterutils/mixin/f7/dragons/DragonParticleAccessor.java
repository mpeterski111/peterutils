package com.peter.peterutils.mixin.f7.dragons;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The shared fields keep the same names across the packet accessor changes in 26.3. */
@Mixin(ClientboundLevelParticlesPacket.class)
public interface DragonParticleAccessor {
    @Accessor("particle") ParticleOptions peterutils$particle();
    @Accessor("count") int peterutils$count();
    @Accessor("x") double peterutils$x();
    @Accessor("y") double peterutils$y();
    @Accessor("z") double peterutils$z();
    @Accessor("xDist") float peterutils$xDist();
    @Accessor("yDist") float peterutils$yDist();
    @Accessor("zDist") float peterutils$zDist();
}
