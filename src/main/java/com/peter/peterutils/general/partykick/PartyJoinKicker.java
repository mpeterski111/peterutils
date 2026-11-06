package com.peter.peterutils.general.partykick;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Watches chat for Hypixel's party-join broadcast. If the joining IGN is on the
 * kick list, announces the kick in party chat, waits 1 second, then fires the kick.
 *
 * Register with PartyJoinKicker.register() from PeterUtilsClient#onInitializeClient().
 *
 * VERIFY: ClientReceiveMessageEvents (net.fabricmc.fabric.api.client.message.v1) is
 * the standard Fabric API chat-receive hook, but I don't have a reference to it
 * elsewhere in your project to confirm it's present/unchanged on your Fabric API
 * version for MC 26.1.2. If it doesn't resolve, check whatever Fabric API artifact
 * you're depending on for the current chat-message event class/package.
 */
public class PartyJoinKicker {
    private static final Logger LOGGER = LoggerFactory.getLogger("PeterUtils/PartyKick");

    // Hypixel's actual wording, e.g. "[MVP+] c305 joined the party." — rank prefix is
    // optional (unranked players have none), punctuation observed as "." not "!", and
    // there's no "has" before "joined". Kept trailing punctuation optional/either in
    // case Hypixel varies it elsewhere (e.g. server restarts joining differently).
    private static final Pattern JOIN_PATTERN =
        Pattern.compile("^(?:\\[[^\\]]+]\\s*)?([A-Za-z0-9_]{1,16}) joined the party[.!]?$");

    private static final int DELAY_TICKS = 30; // 1 second @ 20 tps

    private static final Deque<PendingKick> pending = new ArrayDeque<>();

    private static final class PendingKick {
        final String ign;
        int ticksRemaining;

        PendingKick(String ign, int ticksRemaining) {
            this.ign = ign;
            this.ticksRemaining = ticksRemaining;
        }
    }

    public static void register() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;

            String text = message.getString().trim();
            LOGGER.info("[PartyKick] raw chat: \"{}\"", text);

            Matcher matcher = JOIN_PATTERN.matcher(text);
            if (!matcher.matches()) return;

            String ign = matcher.group(1);
            LOGGER.info("[PartyKick] regex matched join for ign=\"{}\"", ign);

            if (!KickListManager.contains(ign)) {
                LOGGER.info("[PartyKick] \"{}\" is not on the kick list, skipping", ign);
                return;
            }

            String reason = KickListManager.getReason(ign);
            LOGGER.info("[PartyKick] \"{}\" IS on the kick list (reason=\"{}\"), sending kick sequence", ign, reason);
            sendChat("/pc Kicking " + ign + " for " + reason);
            pending.add(new PendingKick(ign, DELAY_TICKS));
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (pending.isEmpty()) return;

            List<PendingKick> due = new ArrayList<>();
            for (PendingKick pk : pending) {
                pk.ticksRemaining--;
                if (pk.ticksRemaining <= 0) {
                    due.add(pk);
                }
            }
            pending.removeAll(due);

            for (PendingKick pk : due) {
                sendChat("/pc !k " + pk.ign);
            }
        });
    }

    private static void sendChat(String command) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null || client.getConnection() == null) return;

        String withoutSlash = command.startsWith("/") ? command.substring(1) : command;
        // Mojmap: ClientPacketListener#sendCommand(String)
        client.getConnection().sendCommand(withoutSlash);
    }
}
