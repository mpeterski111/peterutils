package com.peter.peterutils.mixin.general.chatcopy;

import com.peter.peterutils.MinecraftGuiAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.TextCursorUtils;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextCursorUtils.class)
public abstract class ChatInputCursorMixin {
    @Inject(method = "extractInsertCursor", at = @At("HEAD"), cancellable = true)
    private static void peterutils$hideInsertCursor(GuiGraphicsExtractor graphics, int x, int y,
                                                    int color, int height, CallbackInfo ci) {
        if (MinecraftGuiAccess.screen(Minecraft.getInstance()) instanceof ChatScreen) ci.cancel();
    }

    @Inject(method = "extractAppendCursor", at = @At("HEAD"), cancellable = true)
    private static void peterutils$hideAppendCursor(GuiGraphicsExtractor graphics, Font font,
                                                    int x, int y, int color, boolean shadow, CallbackInfo ci) {
        if (MinecraftGuiAccess.screen(Minecraft.getInstance()) instanceof ChatScreen) ci.cancel();
    }
}
