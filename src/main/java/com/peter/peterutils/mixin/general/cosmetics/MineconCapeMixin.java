package com.peter.peterutils.mixin.general.cosmetics;

import com.peter.peterutils.general.cosmetics.CosmeticsConfig;
import com.peter.peterutils.general.cosmetics.MineconCape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class MineconCapeMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void peterutils$applyLocalCape(CallbackInfoReturnable<PlayerSkin> callback) {
        if ((Object) this == Minecraft.getInstance().player && CosmeticsConfig.get().mineconCapeEnabled) {
            callback.setReturnValue(MineconCape.apply(callback.getReturnValue()));
        }
    }
}
