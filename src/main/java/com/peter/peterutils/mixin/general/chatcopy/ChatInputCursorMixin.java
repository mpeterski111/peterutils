package com.peter.peterutils.mixin.general.chatcopy;

import com.peter.peterutils.MinecraftGuiAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.TextCursorUtils;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EditBox.class)
public abstract class ChatInputCursorMixin {
    @Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/components/TextCursorUtils;isCursorVisible(J)Z"))
    private boolean peterutils$hideChatTypingCursor(long elapsed) {
        return !(MinecraftGuiAccess.screen(Minecraft.getInstance()) instanceof ChatScreen)
            && TextCursorUtils.isCursorVisible(elapsed);
    }
}
