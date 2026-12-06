package com.peter.peterutils.mixin.dungeons.etherwarpfix;

import com.peter.peterutils.dungeons.etherwarpfix.EtherwarpFix;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public abstract class EtherwarpFixMixin {
    @Inject(
            method = "useItemOn",
            at = @At("HEAD"),
            cancellable = true
    )
    private void peterutils$skipEtherwarpBlockInteraction(
            LocalPlayer player,
            InteractionHand hand,
            BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (EtherwarpFix.shouldSkipBlockInteraction(player, hand, hit)) {
            // Skip block interaction and allow normal held-item use.
            cir.setReturnValue(InteractionResult.PASS);
        }
    }
}
