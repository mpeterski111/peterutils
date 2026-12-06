package com.peter.peterutils.mixin.general.chatcopy;

import com.peter.peterutils.MinecraftGuiAccess;
import net.minecraft.client.Minecraft;
import com.peter.peterutils.general.chat.ChatConfig;
import com.peter.peterutils.general.chat.ChatCursorState;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {
    @Shadow protected EditBox input;

    @Inject(method = "init", at = @At("TAIL"))
    private void peterutils$trackChatInput(CallbackInfo ci) {
        ChatCursorState.trackInput(input);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void peterutils$trackRenderedChatInput(net.minecraft.client.gui.GuiGraphicsExtractor graphics,
                                                  int mouseX, int mouseY, float delta, CallbackInfo ci) {
        // Other chat mods can replace the EditBox after init has returned.
        ChatCursorState.trackInput(input);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void peterutils$copyChatMessage(MouseButtonEvent event, boolean doubleClick,
                                            CallbackInfoReturnable<Boolean> cir) {
        Minecraft client = Minecraft.getInstance();
        ChatConfig config = ChatConfig.get();
        if (!config.enabled || !config.shiftClickCopy) return;
        if (event.button() != 0 || !client.hasShiftDown()) return;

        ChatComponent chat = MinecraftGuiAccess.chat(client);
        ChatComponentAccessor access = (ChatComponentAccessor) chat;
        double scale = access.peterutils$getScale();
        double x = event.x() / scale - 4;
        double y = event.y() / scale;
        double chatBottom = Math.floor((client.getWindow().getGuiScaledHeight() - 40) / scale);
        int lineHeight = access.peterutils$getLineHeight();
        if (x < -4 || x > access.peterutils$getWidth() / scale + 8
            || y > chatBottom || y <= chatBottom - chat.getLinesPerPage() * lineHeight) return;

        int visibleLine = (int) Math.floor((chatBottom - y) / lineHeight);
        int lineIndex = access.peterutils$getChatScrollbarPos() + visibleLine;
        List<GuiMessage.Line> lines = access.peterutils$getTrimmedMessages();
        if (lineIndex < 0 || lineIndex >= lines.size()) return;

        String text = lines.get(lineIndex).parent().content().getString();
        client.keyboardHandler.setClipboard(text);
        MinecraftGuiAccess.showOverlay(client, Component.literal("Copied chat message"));
        cir.setReturnValue(true);
    }
}
