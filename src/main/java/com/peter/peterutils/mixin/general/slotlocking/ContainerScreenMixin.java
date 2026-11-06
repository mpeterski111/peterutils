package com.peter.peterutils.mixin.general.slotlocking;

import com.peter.peterutils.general.slotlocking.SlotLocking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class ContainerScreenMixin {
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void peterutils$keyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (SlotLocking.keyPressed((AbstractContainerScreen<?>) (Object) this, event)) cir.setReturnValue(true);
    }

    @Inject(method = "extractSlot", at = @At("TAIL"))
    private void peterutils$renderLockedItem(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        SlotLocking.renderSlot(graphics, (AbstractContainerScreen<?>) (Object) this, slot);
    }

    @Inject(method = "extractContents", at = @At("TAIL"))
    private void peterutils$renderBindings(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        SlotLocking.renderBindings(graphics, (AbstractContainerScreen<?>) (Object) this, mouseX, mouseY);
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void peterutils$clearBinding(CallbackInfo ci) {
        SlotLocking.clearBinding();
    }
}
