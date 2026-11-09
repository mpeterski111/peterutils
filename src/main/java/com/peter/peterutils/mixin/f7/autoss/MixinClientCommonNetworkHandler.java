package com.peter.peterutils.mixin.f7.autoss;
import com.peter.peterutils.f7.autoss.AutoSSLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class MixinClientCommonNetworkHandler {
    @Inject(method = "handlePing", at = @At("TAIL"))
    private void serverTick(ClientboundPingPacket packet, CallbackInfo ci) {
        if (packet.getId() != 0) Minecraft.getInstance().execute(() -> {
            AutoSSLogic.get().onServerTick();
            com.peter.peterutils.f7.storm.StormAlerts.onServerTick();
            com.peter.peterutils.dungeons.invincibility.InvincibilityTimers.onServerTick();
            com.peter.peterutils.dungeons.relic.RelicTimer.onServerTick();
            com.peter.peterutils.f7.dragons.DragonTimers.onServerTick();
        });
    }
}
