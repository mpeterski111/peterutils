package com.peter.peterutils.mixin.dungeons.fastleap;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsClient; // adjust if FastLeapManager is stored elsewhere
import com.peter.peterutils.MinecraftVersionCompat;
import com.peter.peterutils.general.slotlocking.SlotLocking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler; // was: net.minecraft.client.Mouse
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonInfo; // new 26.1 record: (int button, int modifiers) — the button annotation is just a marker, still a plain GLFW int
import net.minecraft.world.item.ItemStack; // was: net.minecraft.item.ItemStack
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CONFIRMED via IntelliJ (26.1 real source): MouseHandler#onButton(long window,
 * MouseButtonInfo info, int action) replaces the old onMouseButton(long, int,
 * int, int). MouseButtonInfo.button() still returns a plain GLFW int constant,
 * so the actual left-click/press check logic is unchanged — just repackaged.
 */
@Mixin(MouseHandler.class)
public class MouseMixin {

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void peterutils$onButton(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        boolean pressed = action == InputConstants.PRESS;
        MinecraftVersionCompat.trackMouseButton(info.button(), pressed);
        if (pressed && MinecraftGuiAccess.screen(client) instanceof AbstractContainerScreen<?> screen
            && SlotLocking.mousePressed(screen, info)) {
            ci.cancel();
            return;
        }
        if (MinecraftVersionCompat.portableMouseButton(info.button()) != 0 || !pressed) return;

        if (client.player == null || MinecraftGuiAccess.screen(client) != null || PeterUtilsClient.getFastLeapConfig() == null) return;

        ItemStack held = client.player.getMainHandItem();
        boolean holdingSpiritLeap = com.peter.peterutils.dungeons.fastleap.FastLeapConfig.SPIRIT_LEAP_ITEM_NAMES.stream()
            .anyMatch(match -> held.getHoverName().getString().contains(match));

        if (!holdingSpiritLeap) return;

        boolean handled = PeterUtilsClient.getFastLeapManager().tryFastLeap(client);
        if (handled) {
            ci.cancel();
        }
    }
}
