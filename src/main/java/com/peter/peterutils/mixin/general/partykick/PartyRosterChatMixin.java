package com.peter.peterutils.mixin.general.partykick;

import com.peter.peterutils.general.partykick.PartyJoinKicker;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public abstract class PartyRosterChatMixin {
    @Inject(method = {"addClientSystemMessage", "addServerSystemMessage"}, at = @At("HEAD"), cancellable = true)
    private void peterutils$hideReformattedRoster(Component message, CallbackInfo ci) {
        if (!PartyJoinKicker.allowDisplayedRoster(message.getString())) ci.cancel();
    }
}
