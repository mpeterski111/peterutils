package com.peter.peterutils.mixin.general.freelook;

import com.peter.peterutils.general.freelook.Freelook;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(MouseHandler.class)
public abstract class FreelookMouseMixin {
    @Redirect(method = "turnPlayer", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void peterutils$turnCameraInstead(LocalPlayer player, double x, double y) {
        if (!Freelook.turnCamera(player, x, y)) player.turn(x, y);
    }
}
