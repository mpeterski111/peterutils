package com.peter.peterutils.mixin.general.autoclicker;

import com.peter.peterutils.general.autoclicker.AutoclickerClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Counts attacks and bypasses the air-miss delay only during autoclick pulses. */
@Mixin(Minecraft.class)
public abstract class MinecraftAttackMixin {

    @Shadow
    protected int missTime;

    @Inject(method = "startAttack()Z", at = @At("HEAD"), cancellable = true)
    private void peterutils$bypassMissPenalty(CallbackInfoReturnable<Boolean> cir) {
        com.peter.peterutils.general.autoclicker.CpsCounter.recordAttack();
        if (!AutoclickerClient.isPulsing()) {
            return;
        }

        this.missTime = 0;
    }

    @Inject(method = "continueAttack(Z)V", at = @At("HEAD"), cancellable = true)
    private void peterutils$respectMiningControls(boolean held, CallbackInfo ci) {
        // A preceding air swing sets missTime after startAttack returns. Clear
        // that delay when moving onto a block instead of pausing held mining.
        if (AutoclickerClient.miningInput(false)) this.missTime = 0;
    }

    @ModifyVariable(method = "continueAttack(Z)V", at = @At("HEAD"), argsOnly = true)
    private boolean peterutils$holdForMining(boolean held) {
        return AutoclickerClient.miningInput(held);
    }
}
