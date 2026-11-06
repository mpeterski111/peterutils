package com.peter.peterutils;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;

public final class ChatMessages {
    private ChatMessages() { }

    public static MutableComponent grey(String message) {
        return Component.literal(message.replaceAll("§[0-9a-fk-or]", ""))
            .withStyle(style -> style.withColor(TextColor.fromRgb(0xD3D3D3)));
    }
}
