package com.peter.peterutils.mixin.general.slotlocking;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.general.slotlocking.SlotLocking;
import com.peter.peterutils.general.slotlocking.SlotLockingConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = MinecraftGuiAccess.HUD_CLASS)
public class HotbarLockStarMixin {
    @Inject(method = "extractSlot", at = @At("TAIL"))
    private void peterutils$renderHotbarLockStar(GuiGraphicsExtractor graphics, int x, int y,
                                                 DeltaTracker deltaTracker, Player player,
                                                 ItemStack stack, int seed, CallbackInfo ci) {
        if (SlotLockingConfig.get().lockItem && SlotLockingConfig.get().hotbarStars
            && SlotLocking.isUuidLocked(stack)) {
            SlotLocking.renderLockStar(graphics, x, y);
        }
    }
}
