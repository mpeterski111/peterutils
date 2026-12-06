package com.peter.peterutils.mixin.f7.dragons;

import com.peter.peterutils.f7.dragons.DragonPacketTiming;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Observe arrival times before the packet is queued on the client thread, like Noamm. */
@Mixin(Connection.class)
public abstract class DragonNetworkPacketMixin {
    @Unique private final DragonPacketTiming peterutils$dragonTiming = new DragonPacketTiming();

    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V",
        at = @At("HEAD"))
    private void peterutils$dragonServerTick(ChannelHandlerContext context, Packet<?> packet, CallbackInfo ci) {
        Connection connection = (Connection) (Object) this;
        if (connection.getReceiving() == PacketFlow.CLIENTBOUND) {
            peterutils$dragonTiming.received(connection, packet, System.nanoTime());
        }
    }
}
