package com.peter.peterutils.mixin.f7.lightshelper;

import com.peter.peterutils.f7.lightshelper.LightsHelper;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundManager.class)
public abstract class LightsSoundMixin {
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void muteDeviceClick(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        if (com.peter.peterutils.general.etherwarp.EtherwarpHelper.replaceSound(sound)
            || LightsHelper.muteSound(sound)) cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
    }
}
