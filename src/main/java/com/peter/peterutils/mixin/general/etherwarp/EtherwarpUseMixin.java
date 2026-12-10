package com.peter.peterutils.mixin.general.etherwarp;

import com.peter.peterutils.general.etherwarp.EtherwarpHelper;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class EtherwarpUseMixin {
    @Inject(method = "startUseItem", at = @At("HEAD"))
    private void peterutils$trackTeleportUse(CallbackInfo ci) {
        EtherwarpHelper.onUse();
        com.peter.peterutils.general.ragtimer.RagTimer.onUse();
    }
}
