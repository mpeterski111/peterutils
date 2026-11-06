package com.peter.peterutils.mixin.f7.autoss;
import com.peter.peterutils.f7.autoss.AutoSSLogic;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(LocalPlayer.class)
public abstract class AutoSSSwingMixin {
    @Inject(method = "swing(Lnet/minecraft/world/InteractionHand;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void suppressAutoSwing(InteractionHand hand, CallbackInfo ci) {
        if (AutoSSLogic.get().suppressSwing()) ci.cancel();
    }
}
