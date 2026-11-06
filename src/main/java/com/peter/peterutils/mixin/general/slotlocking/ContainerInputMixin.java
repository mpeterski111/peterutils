package com.peter.peterutils.mixin.general.slotlocking;

import com.peter.peterutils.general.slotlocking.SlotLocking;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public class ContainerInputMixin {
    @Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
    private void peterutils$protectItem(int containerId, int slotNumber, int button, ContainerInput action,
                                       Player player, CallbackInfo ci) {
        if (SlotLocking.interceptContainerInput(slotNumber, action)) ci.cancel();
    }
}
