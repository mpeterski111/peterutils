package com.peter.peterutils.mixin.f7.autoss;

import com.peter.peterutils.f7.autoss.AutoSSLogic;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HIGHEST-RISK FILE IN THE MERGE. Converted from Yarn's ClientPlayNetworkHandler
 * to Mojang's ClientPacketListener, but I can't compile against the actual
 * mapped jar here, so please verify these three items in your IDE before
 * building (ctrl/cmd-click each method name to confirm it resolves):
 *   1. Method names: handleBlockUpdate / handleChunkBlocksUpdate / handleSystemChat
 *      are my best-effort guess at the official Mojang names for what Yarn
 *      calls onBlockUpdate / onChunkDeltaUpdate / onGameMessage.
 *   2. ClientboundBlockUpdatePacket accessors: I used .getPos() / .getBlockState() -
 *      these may instead be plain record accessors like .pos() / .newState().
 *   3. ClientboundSectionBlocksUpdatePacket iteration: I used .runUpdates(...) as
 *      the closest equivalent to Yarn's .visitUpdates(...) - the callback shape
 *      (BiConsumer<BlockPos, BlockState>) may differ slightly.
 * ClientboundSystemChatPacket.content()/.overlay() are unchanged since that
 * class is a record with those exact accessor names in both mapping sets.
 */
@Mixin(ClientPacketListener.class)
public abstract class MixinClientPacketListener {

    @Inject(method = "handleBlockUpdate", at = @At("HEAD"))
    private void onBlockUpdate(ClientboundBlockUpdatePacket packet, CallbackInfo ci) {
        AutoSSLogic.get().onBlockChange(packet.getPos(), packet.getBlockState());
    }

    @Inject(method = "handleChunkBlocksUpdate", at = @At("HEAD"))
    private void onChunkDeltaUpdate(ClientboundSectionBlocksUpdatePacket packet, CallbackInfo ci) {
        packet.runUpdates((pos, state) ->
            AutoSSLogic.get().onSectionBlocksUpdate(pos, state)
        );
    }

    @Inject(method = "handleSystemChat", at = @At("HEAD"))
    private void onGameMessage(ClientboundSystemChatPacket packet, CallbackInfo ci) {
        if (packet.overlay()) return;
        com.peter.peterutils.f7.lightshelper.LightsHelper.onChat(packet.content().getString());
        com.peter.peterutils.f7.termreminder.TermReminder.onChat(packet.content().getString());
        com.peter.peterutils.PeterUtilsClient.handleFastLeapChat(packet.content().getString());
        com.peter.peterutils.f7.storm.StormAlerts.onChat(packet.content().getString());
        com.peter.peterutils.f7.storm.StormTimer.onChat(packet.content().getString());
        com.peter.peterutils.dungeons.invincibility.InvincibilityTimers.onChat(packet.content().getString());
        com.peter.peterutils.dungeons.relic.RelicTimer.onChat(packet.content().getString());
        AutoSSLogic.get().onChat(packet.content().getString());
    }
}
