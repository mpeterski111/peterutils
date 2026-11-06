package com.peter.peterutils.mixin.general.chatcopy;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(ChatComponent.class)
public interface ChatComponentAccessor {
    @Accessor("trimmedMessages") List<GuiMessage.Line> peterutils$getTrimmedMessages();
    @Accessor("chatScrollbarPos") int peterutils$getChatScrollbarPos();
    @Invoker("getScale") double peterutils$getScale();
    @Invoker("getWidth") int peterutils$getWidth();
    @Invoker("getLineHeight") int peterutils$getLineHeight();
}
