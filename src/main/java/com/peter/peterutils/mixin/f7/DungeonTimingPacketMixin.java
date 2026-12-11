package com.peter.peterutils.mixin.f7;

import com.peter.peterutils.f7.terminaltimes.TerminalTimes;
import com.peter.peterutils.dungeons.relic.RelicTimer;
import com.peter.peterutils.f7.dragons.DragonTimers;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.network.PacketProcessor$ListenerAndPacket", priority = 1100)
public abstract class DungeonTimingPacketMixin {
    @Shadow @Final private Packet<?> packet;
    @Shadow @Final private PacketListener listener;

    @Inject(method = "handle", at = @At("HEAD"))
    private void peterutils$observeTimingCues(CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (listener == client.getConnection()) peterutils$observe(client, packet);
    }

    @Unique
    private static void peterutils$observe(Minecraft client, Packet<?> packet) {
        if (!(packet instanceof ClientboundBundlePacket)) {
            DragonTimers.onGamePacket(client, packet);
            com.peter.peterutils.slayer.sven.SvenHelper.onGamePacket(client, packet);
            com.peter.peterutils.general.ragtimer.RagTimer.onGamePacket(client, packet);
        }
        if (packet instanceof ClientboundSystemChatPacket chat && !chat.overlay()) {
            String message = chat.content().getString();
            com.peter.peterutils.slayer.bossspawn.SlayerBossSpawned.onServerMessage(client, message);
            TerminalTimes.observePhaseMessage(message);
            RelicTimer.onChat(client, message);
        } else if (packet instanceof ClientboundSoundPacket sound) {
            RelicTimer.onSound(client, sound);
        } else if (packet instanceof ClientboundBundlePacket bundle) {
            for (Packet<?> nested : bundle.subPackets()) peterutils$observe(client, nested);
        }
    }
}
