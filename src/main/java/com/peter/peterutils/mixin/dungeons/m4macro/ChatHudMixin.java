package com.peter.peterutils.mixin.dungeons.m4macro;

import com.peter.peterutils.dungeons.m4macro.M4MacroClient;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.regex.Pattern;

/**
 * VERIFY (still needed!): the descriptor below is a guess based on the old
 * Component-only overload. It's marked require = 0 so a bad guess no longer
 * hard-crashes the game -- but it also means the mixin will SILENTLY do
 * nothing if the target isn't found. Check your log for a line like:
 *   "@Inject annotation on onChatMessage could not find any targets"
 * If you see that, the dungeon-entry detection is NOT running, and you
 * still need to fix the descriptor below using the steps in chat.
 */
@Mixin(ChatComponent.class)
public class ChatHudMixin {

    // Matches: optional "[RANK] " then any IGN then " entered <dungeon>!"
    private static final Pattern DUNGEON_ENTRY = Pattern.compile(
            "^(?:\\[\\S+\\]\\s+)?\\S+ entered .+!$"
    );

    // require = 0  -> missing target logs a warning instead of throwing
    // expect = 0   -> suppresses the "expected 1 target" hard error too
    @Inject(
            method = "addMessage(Lnet/minecraft/network/chat/Component;)V",
            at = @At("HEAD"),
            require = 0,
            expect = 0
    )
    private void onChatMessage(Component message, CallbackInfo ci) {
        if (!M4MacroClient.isEnabled()) return;

        String raw = message.getString();
        if (DUNGEON_ENTRY.matcher(raw).matches()) {
            M4MacroClient.disableFromDungeon();
        }
    }
}
