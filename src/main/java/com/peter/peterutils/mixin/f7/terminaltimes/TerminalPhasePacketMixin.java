package com.peter.peterutils.mixin.f7.terminaltimes;

import com.peter.peterutils.f7.terminaltimes.TerminalTimes;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.network.PacketProcessor$ListenerAndPacket", priority = 1100)
public abstract class TerminalPhasePacketMixin {
    @Shadow @Final private Packet<?> packet;
    @Shadow @Final private PacketListener listener;

    @Inject(method = "handle", at = @At("HEAD"))
    private void peterutils$observePhaseMessages(CallbackInfo ci) {
        if (packet instanceof ClientboundSystemChatPacket chat && !chat.overlay()
            && listener == Minecraft.getInstance().getConnection()) {
            TerminalTimes.observePhaseMessage(chat.content().getString());
        }
    }
}
