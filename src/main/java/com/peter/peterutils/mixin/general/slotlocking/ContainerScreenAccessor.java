package com.peter.peterutils.mixin.general.slotlocking;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccessor {
    @Accessor("hoveredSlot") Slot peterutils$getHoveredSlot();
    @Accessor("leftPos") int peterutils$getLeftPos();
    @Accessor("topPos") int peterutils$getTopPos();
}
