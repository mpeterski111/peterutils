package com.peter.peterutils.mixin.dungeons.fastleap;

import com.peter.peterutils.PeterUtilsClient; // adjust if FastLeapManager is stored elsewhere
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler; // was: net.minecraft.client.Mouse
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
        if (info.button() != InputConstants.MOUSE_BUTTON_LEFT || action != InputConstants.PRESS) return;

        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui.screen() != null || PeterUtilsClient.getFastLeapConfig() == null) return;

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
