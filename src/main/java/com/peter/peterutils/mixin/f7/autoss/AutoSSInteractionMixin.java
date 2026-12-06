package com.peter.peterutils.mixin.f7.autoss;
import com.peter.peterutils.f7.autoss.AutoSSLogic;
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
public abstract class AutoSSInteractionMixin {
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void onRightClick(LocalPlayer player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        AutoSSLogic logic = AutoSSLogic.get();
        logic.onRightClick(hit.getBlockPos());
        if (logic.onInteraction(hit.getBlockPos(), true)) cir.setReturnValue(InteractionResult.FAIL);
    }
    @Inject(method = "startDestroyBlock", at = @At("HEAD"), cancellable = true)
    private void onLeftClick(BlockPos pos, Direction face, CallbackInfoReturnable<Boolean> cir) {
        AutoSSLogic.get().onLeftClick(pos);
        if (AutoSSLogic.get().onInteraction(pos, false)) cir.setReturnValue(false);
    }
}
