package com.peter.peterutils.mixin.general.slotlocking;

import com.peter.peterutils.PeterUtilsClient;
import com.peter.peterutils.general.slotlocking.SlotLocking;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public class LocalPlayerDropMixin {
    @Inject(method = "drop(Z)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void peterutils$protectHotbarDrop(boolean all, CallbackInfoReturnable<Boolean> cir) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        // Hypixel uses the vanilla drop action (Q) to activate dungeon ultimates.
        // Let that action reach the server while in a dungeon instead of treating
        // it as an attempt to discard the selected locked item.
        if (PeterUtilsClient.isInDungeon()) return;
        if (SlotLocking.blockHotbarDrop(player.getInventory().getSelectedItem())) cir.setReturnValue(false);
    }
}
