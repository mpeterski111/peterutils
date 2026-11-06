package com.peter.peterutils.mixin.f7.autoss;

import com.peter.peterutils.f7.autoss.AutoSSLogic;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Minecraft 26.3 handles local swings through the inherited animation method. */
@Mixin(LivingEntity.class)
public abstract class AutoSSSwingAnimationMixin {
    @Inject(method = "swing(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/component/SwingAnimation;Z)Z",
        at = @At("HEAD"), cancellable = true, require = 0)
    private void suppressAutoSwing(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof LocalPlayer && AutoSSLogic.get().suppressSwing()) {
            cir.setReturnValue(false);
        }
    }
}
