package com.peter.peterutils.mixin.general.slotlocking;

import com.peter.peterutils.PeterUtilsClient;
import com.peter.peterutils.general.slotlocking.SlotLocking;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public class ContainerInputMixin {
    @Inject(method = "dropItem(Lnet/minecraft/client/player/LocalPlayer;Z)V",
        at = @At("HEAD"), cancellable = true, require = 0)
    private void peterutils$protectHotbarDrop(LocalPlayer player, boolean all, CallbackInfo ci) {
        if (!PeterUtilsClient.isInDungeon() && SlotLocking.blockHotbarDrop(player.getInventory().getSelectedItem())) {
            ci.cancel();
        }
    }

    @Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
    private void peterutils$protectItem(int containerId, int slotNumber, int button, ContainerInput action,
                                       Player player, CallbackInfo ci) {
        if (SlotLocking.interceptContainerInput(slotNumber, action)) ci.cancel();
    }
}
