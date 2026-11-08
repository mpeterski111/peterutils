package com.peter.peterutils.mixin.f7.storm;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.f7.storm.StormEnrageWarning;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = MinecraftGuiAccess.HUD_CLASS)
public abstract class StormHudMixin {
    @Inject(method = {"setTitle", "setSubtitle"}, at = @At("HEAD"), cancellable = true)
    private void peterutils$hideStormWarningTitle(Component text, CallbackInfo ci) {
        if (text != null && StormEnrageWarning.matches(text.getString())) ci.cancel();
    }

    @Inject(method = "setOverlayMessage", at = @At("HEAD"), cancellable = true)
    private void peterutils$hideStormWarningOverlay(Component text, boolean animateColor, CallbackInfo ci) {
        if (text != null && StormEnrageWarning.matches(text.getString())) ci.cancel();
    }
}
