package com.peter.peterutils.mixin.general.blockbreaksound;

import com.peter.peterutils.general.blockbreaksound.BlockBreakSoundConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelEventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.LevelEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Keeps the vanilla block-destroy particles while suppressing only its sound.
 * All unrelated level-event sounds are passed through unchanged.
 */
@Mixin(LevelEventHandler.class)
public abstract class LevelEventHandlerMixin {
    @Redirect(
        method = "levelEvent(ILnet/minecraft/core/BlockPos;I)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;playLocalSound(Lnet/minecraft/core/BlockPos;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"
        )
    )
    private void peterutils$replaceVanillaBreakSound(
        ClientLevel level,
        BlockPos soundPos,
        SoundEvent sound,
        SoundSource source,
        float volume,
        float pitch,
        boolean distanceDelay,
        int eventType,
        BlockPos eventPos,
        int data
    ) {
        if (eventType == LevelEvent.PARTICLES_DESTROY_BLOCK && BlockBreakSoundConfig.get().enabled) {
            return;
        }
        level.playLocalSound(soundPos, sound, source, volume, pitch, distanceDelay);
    }
}
