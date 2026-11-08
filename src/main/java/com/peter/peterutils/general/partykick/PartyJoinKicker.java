package com.peter.peterutils.general.partykick;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

import java.util.Locale;

/** Connects the party kick session to Hypixel game messages and client ticks. */
public final class PartyJoinKicker {
    private static ClientPacketListener connection;
    private static PartyKickSession session = new PartyKickSession();

    private PartyJoinKicker() { }

    public static void register() {
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            Minecraft client = Minecraft.getInstance();
            if (overlay || !isHypixel(client)) return true;
            syncConnection(client);
            return session.allowMessage(message.getString(), client.player.getGameProfile().name(), KickListManager.getAll());
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            syncConnection(client);
            if (isHypixel(client)) session.tick(KickListManager.getAll(), connection::sendCommand);
        });
    }

    public static boolean requestScan() {
        Minecraft client = Minecraft.getInstance();
        if (!PartyKickConfig.get().enabled || !isHypixel(client)) return false;
        syncConnection(client);
        session.requestScan();
        return true;
    }

    public static boolean allowDisplayedRoster(String message) {
        Minecraft client = Minecraft.getInstance();
        if (!isHypixel(client)) return true;
        syncConnection(client);
        return session.allowDisplayedRoster(message, client.player.getGameProfile().name(), KickListManager.getAll());
    }

    public static void setEnabled(boolean enabled) {
        var config = PartyKickConfig.get();
        config.enabled = enabled;
        session.setEnabled(enabled);
        config.save();
    }

    private static boolean isHypixel(Minecraft client) {
        if (client.player == null || client.getConnection() == null || client.getCurrentServer() == null) return false;
        String host = client.getCurrentServer().ip.split(":", 2)[0].toLowerCase(Locale.ROOT);
        return host.equals("hypixel.net") || host.endsWith(".hypixel.net");
    }

    private static void syncConnection(Minecraft client) {
        ClientPacketListener current = client.getConnection();
        if (connection == current) return;
        connection = current;
        session = new PartyKickSession();
        session.setEnabled(PartyKickConfig.get().enabled);
    }
}
