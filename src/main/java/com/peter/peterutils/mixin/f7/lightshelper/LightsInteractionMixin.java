package com.peter.peterutils.mixin.f7.lightshelper;

import com.peter.peterutils.f7.lightshelper.LightsHelper;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public abstract class LightsInteractionMixin {
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void blockLeverUse(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
                               CallbackInfoReturnable<InteractionResult> cir) {
        BlockPos visibleLever = LightsHelper.visibleLeverForWallHit(hit);
        if (visibleLever != null) {
            BlockHitResult leverHit = new BlockHitResult(hit.getLocation(), hit.getDirection(), visibleLever, hit.isInside());
            cir.setReturnValue(((MultiPlayerGameMode) (Object) this).useItemOn(player, hand, leverHit));
            return;
        }
        if (LightsHelper.shouldBlockUse(hit)) {
            cir.setReturnValue(InteractionResult.FAIL);
            return;
        }
        LightsHelper.onLeverClick(hit.getBlockPos());
    }

    @Inject(method = {"startDestroyBlock", "continueDestroyBlock"}, at = @At("HEAD"), cancellable = true)
    private void blockLeverAttack(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (LightsHelper.isHidden(pos)) cir.setReturnValue(false);
    }
}
