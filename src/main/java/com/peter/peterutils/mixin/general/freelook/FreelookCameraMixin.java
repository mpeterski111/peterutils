package com.peter.peterutils.mixin.general.freelook;

import com.peter.peterutils.general.freelook.Freelook;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Camera.class)
public abstract class FreelookCameraMixin {
    @Inject(method = "update", at = @At("HEAD"))
    private void peterutils$updateFreelook(DeltaTracker delta, CallbackInfo callback) {
        Freelook.update(Minecraft.getInstance());
    }

    @ModifyArgs(method = "alignWithEntity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/Camera;setRotation(FF)V"))
    private void peterutils$useFreelookAngles(Args angles) {
        if (Freelook.active()) {
            angles.set(0, Freelook.yaw());
            angles.set(1, Freelook.pitch());
        }
    }
}
