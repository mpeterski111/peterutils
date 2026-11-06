package com.peter.peterutils.mixin.general.hidetooltip;

import com.peter.peterutils.general.hidetooltip.HideTooltipConfig;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Confirmed against Minecraft 26.1.2 source (net.minecraft.client.gui.Gui):
 * the old renderSelectedItemName(GuiGraphics) was renamed to
 * extractSelectedItemName(GuiGraphicsExtractor) as part of the render/extract
 * split introduced this version. Signature otherwise unchanged.
 */
@Mixin(Gui.class)
public class InGameHudMixin {

    // require = 1 (default) is fine again now that the target is correct --
    // if a future update renames this again, we WANT a loud crash so it's
    // obvious immediately instead of silently no-oping.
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
