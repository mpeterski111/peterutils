package com.peter.peterutils.mixin.f7.storm;

import com.peter.peterutils.f7.storm.StormEnrageWarning;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Connection.class, priority = 1100)
public abstract class StormTitlePacketMixin {
    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V",
        at = @At("HEAD"), cancellable = true)
    private void peterutils$hideStormTitlePacket(ChannelHandlerContext context, Packet<?> packet, CallbackInfo ci) {
        if (packet instanceof ClientboundSetTitleTextPacket title && StormEnrageWarning.matches(title.text().getString())
            || packet instanceof ClientboundSetSubtitleTextPacket subtitle && StormEnrageWarning.matches(subtitle.text().getString())) {
            ci.cancel();
        }
    }
}
