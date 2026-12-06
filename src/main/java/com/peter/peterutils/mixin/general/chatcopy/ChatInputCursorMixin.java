package com.peter.peterutils.mixin.general.chatcopy;

import com.peter.peterutils.general.chat.ChatCursorState;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.TextCursorUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Hide the chat input's caret without changing its keyboard focus or selection. */
@Mixin(EditBox.class)
public abstract class ChatInputCursorMixin {
    @Redirect(
        method = "extractWidgetRenderState",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/TextCursorUtils;isCursorVisible(J)Z")
    )
    private boolean peterutils$chatCursorVisible(long elapsed) {
        return !ChatCursorState.isChatInput(this) && TextCursorUtils.isCursorVisible(elapsed);
    }

    @Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/components/TextCursorUtils;extractInsertCursor(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIII)V"))
    private void peterutils$hideRenderedInsertCursor(GuiGraphicsExtractor graphics, int x, int y, int color, int height) {
        if (!ChatCursorState.isChatInput(this)) TextCursorUtils.extractInsertCursor(graphics, x, y, color, height);
    }

    @Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/components/TextCursorUtils;extractAppendCursor(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIIZ)V"))
    private void peterutils$hideRenderedAppendCursor(GuiGraphicsExtractor graphics, Font font, int x, int y, int color, boolean shadow) {
        if (!ChatCursorState.isChatInput(this)) TextCursorUtils.extractAppendCursor(graphics, font, x, y, color, shadow);
    }
}
