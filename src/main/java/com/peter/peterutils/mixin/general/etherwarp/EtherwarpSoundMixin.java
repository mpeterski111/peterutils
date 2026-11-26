package com.peter.peterutils.mixin.general.etherwarp;

import com.peter.peterutils.general.etherwarp.EtherwarpHelper;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundEngine.class)
public abstract class EtherwarpSoundMixin {
    // Immediate, delayed, and directly queued sounds all reach the engine.
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void peterutils$replaceTeleportSound(SoundInstance sound,
                                                CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        if (EtherwarpHelper.replaceSound(sound)) cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
    }
}
