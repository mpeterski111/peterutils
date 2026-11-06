package com.peter.peterutils.mixin.general.hidetooltip;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.general.hidetooltip.HideTooltipConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = MinecraftGuiAccess.HUD_CLASS)
public class InGameHudMixin {

    @Inject(
            method = "extractSelectedItemName",
            at = @At("HEAD"),
            cancellable = true
    )
    private void hideSelectedItemName(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (HideTooltipConfig.get().tooltipHidden) {
            ci.cancel();
        }
    }
}
