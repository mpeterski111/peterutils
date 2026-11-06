package com.peter.peterutils.mixin.f7.lightshelper;

import com.peter.peterutils.f7.lightshelper.LightsHelper;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
public abstract class LightsLevelMixin {
    // Server corrections call Level.setBlock directly, bypassing the override below.
    // Replace their visible state while allowing vanilla prediction bookkeeping to run.
    @ModifyVariable(method = "setServerVerifiedBlockState", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private BlockState maskServerLever(BlockState state, BlockPos pos, BlockState original, int flags) {
        return LightsHelper.interceptUpdate((ClientLevel) (Object) this, pos, state)
            ? Blocks.AIR.defaultBlockState() : state;
    }

    @Inject(method = "setBlock", at = @At("HEAD"), cancellable = true)
    private void hideUpdatedLever(BlockPos pos, BlockState state, int flags, int recursion,
                                  CallbackInfoReturnable<Boolean> cir) {
        if (LightsHelper.interceptUpdate((ClientLevel) (Object) this, pos, state)) cir.setReturnValue(false);
    }
}
