package com.peter.peterutils.general.partykick;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

/** Scans Hypixel's party roster and relays kick-list matches through party chat. */
public final class PartyJoinKicker {
    private static final Pattern ROSTER_HEADER = Pattern.compile("^Party Members \\((\\d{1,3})\\)$");
    private static final Pattern ROSTER_ROW = Pattern.compile("^Party (?:Leader|Moderators?|Members):\\s*(.*)$");
    private static final Pattern MEMBERSHIP_CHANGE = Pattern.compile(
        "^(?:\\[[^]]+\\]\\s*)?([A-Za-z0-9_]{1,16}) (joined|has joined|left|has left|was kicked from|has been removed from) the party[.!]?$",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern RANK = Pattern.compile("\\[[^]]+\\]");
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-or]");
    private static final String ROSTER_DIVIDER = "-----------------------------------------------------";
    private static final int SCAN_INTERVAL = 20 * 60;
    private static final int COMMAND_DELAY = 30;
    private static final int RATE_LIMIT_BACKOFF = 60;

    private static final Map<String, String> roster = new LinkedHashMap<>();
    private static final Map<String, String> incomingRoster = new LinkedHashMap<>();
    private static final Set<String> notified = new HashSet<>();
    private static final Set<String> retriedNotices = new HashSet<>();
    private static ClientPacketListener connection;
    private static Map<String, String> lastList;
    private static int tick;
    private static int nextScan;
    private static int nextPeriodicScan;
    private static int rosterDeadline;
    private static int expectedMembers;
    private static int nextCommand;
    private static boolean scanRequested;
    private static boolean awaitingRoster;
    private static boolean inParty;
    private static int silentRosterUntil;
    private static boolean sawSilentRosterHeader;
    private static String pendingKick;

    private PartyJoinKicker() { }

    public static void register() {
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            Minecraft client = Minecraft.getInstance();
            if (overlay || !isHypixel(client)) return true;
            syncConnection(client);
            boolean hide = true;
            for (String line : message.getString().split("\\R", -1)) {
                String plain = FORMATTING.matcher(line).replaceAll("").strip();
                hide &= isSilentRosterLine(plain);
                readLine(plain, client);
            }
            return !hide;
        });
        ClientTickEvents.END_CLIENT_TICK.register(PartyJoinKicker::tick);
    }

    public static boolean requestScan() {
        Minecraft client = Minecraft.getInstance();
        if (!isHypixel(client)) return false;
        syncConnection(client);
        scanRequested = true;
        return true;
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
        resetParty();
        lastList = null;
        nextScan = tick + COMMAND_DELAY;
        nextCommand = tick;
    }

    private static void resetParty() {
        roster.clear();
        incomingRoster.clear();
        notified.clear();
        retriedNotices.clear();
        expectedMembers = 0;
        pendingKick = null;
        scanRequested = false;
        awaitingRoster = false;
        inParty = false;
        silentRosterUntil = 0;
        sawSilentRosterHeader = false;
    }

    private static boolean isSilentRosterLine(String line) {
        if (tick >= silentRosterUntil) return false;
        if (ROSTER_HEADER.matcher(line).matches()) {
            sawSilentRosterHeader = true;
            return true;
        }
        if (line.equals(ROSTER_DIVIDER)) {
            if (sawSilentRosterHeader && !awaitingRoster) silentRosterUntil = 0;
            return true;
        }
        return notInParty(line.toLowerCase(Locale.ROOT))
            || (sawSilentRosterHeader && (line.isEmpty() || ROSTER_ROW.matcher(line).matches()));
    }

    private static boolean notInParty(String lower) {
        return lower.startsWith("you are not in a party") || lower.startsWith("you are not currently in a party");
    }

    private static void readLine(String line, Minecraft client) {
        String lower = line.toLowerCase(Locale.ROOT);
        if (lower.equals("woah slow down, you're doing that too fast!")) {
            nextCommand = Math.max(nextCommand, tick + RATE_LIMIT_BACKOFF);
            if (awaitingRoster) {
                awaitingRoster = false;
                if (tick < silentRosterUntil) nextPeriodicScan = tick;
                else scanRequested = true;
                silentRosterUntil = 0;
            } else if (pendingKick != null) {
                if (retriedNotices.add(pendingKick)) notified.remove(pendingKick);
                pendingKick = null;
            }
            return;
        }
        if (notInParty(lower) || lower.startsWith("you left the party")
            || lower.startsWith("you have been kicked from the party") || lower.startsWith("you have been removed from the party")
            || lower.contains(" has disbanded the party") || lower.startsWith("the party was disbanded")
            || lower.startsWith("the party has been disbanded")) {
            resetParty();
            return;
        }
        var membership = MEMBERSHIP_CHANGE.matcher(line);
        if (membership.matches()) {
            String name = membership.group(1).toLowerCase(Locale.ROOT);
            if (!membership.group(2).toLowerCase(Locale.ROOT).endsWith("joined")) {
                roster.remove(name);
                notified.remove(name);
                retriedNotices.remove(name);
                if (name.equals(pendingKick)) pendingKick = null;
            }
            onPartyChanged();
            return;
        }
        if (lower.startsWith("you have joined ") && lower.contains("party")) {
            resetParty();
            onPartyChanged();
            return;
        }

        var header = ROSTER_HEADER.matcher(line);
        if (header.matches()) {
            incomingRoster.clear();
            expectedMembers = Integer.parseInt(header.group(1));
            rosterDeadline = tick + 100;
            return;
        }
        if (expectedMembers == 0 || tick >= rosterDeadline) return;
        var row = ROSTER_ROW.matcher(line);
        if (!row.matches()) return;
        String names = RANK.matcher(row.group(1)).replaceAll("");
        for (String name : names.split("[\\s●•○◉,]+")) {
            if (KickListManager.validIgn(name)) incomingRoster.put(name.toLowerCase(Locale.ROOT), name);
        }

        String local = client.player.getName().getString().toLowerCase(Locale.ROOT);
        if (incomingRoster.size() == expectedMembers && incomingRoster.containsKey(local)) {
            roster.clear();
            roster.putAll(incomingRoster);
            notified.retainAll(roster.keySet());
            retriedNotices.retainAll(roster.keySet());
            if (pendingKick != null && !roster.containsKey(pendingKick)) pendingKick = null;
            expectedMembers = 0;
            awaitingRoster = false;
            inParty = true;
        }
    }

    private static void onPartyChanged() {
        inParty = true;
        nextPeriodicScan = tick;
        nextCommand = Math.max(nextCommand, tick + COMMAND_DELAY);
    }

    private static void tick(Minecraft client) {
        tick++;
        syncConnection(client);
        if (!isHypixel(client)) return;
        Map<String, String> list = KickListManager.getAll();
        if (!list.equals(lastList)) {
            notified.retainAll(list.keySet());
            retriedNotices.retainAll(list.keySet());
            if (!list.isEmpty()) nextPeriodicScan = tick;
            lastList = list;
        }
        if (awaitingRoster && tick >= rosterDeadline) awaitingRoster = false;
        if (tick < nextCommand) return;
        if (pendingKick != null) {
            String name = roster.get(pendingKick);
            if (name != null && list.containsKey(pendingKick)) connection.sendCommand("pc !k " + name);
            pendingKick = null;
            nextCommand = tick + COMMAND_DELAY;
            return;
        }
        if (tick >= nextScan && (scanRequested
            || (inParty && !list.isEmpty() && tick >= nextPeriodicScan))) {
            boolean manualScan = scanRequested;
            scanRequested = false;
            awaitingRoster = true;
            rosterDeadline = tick + 100;
            silentRosterUntil = manualScan ? 0 : rosterDeadline;
            sawSilentRosterHeader = false;
            nextScan = tick + 2 * COMMAND_DELAY;
            nextPeriodicScan = tick + SCAN_INTERVAL;
            nextCommand = tick + COMMAND_DELAY;
            connection.sendCommand("party list");
            return;
        }
        if (awaitingRoster) return;
        for (var member : roster.entrySet()) {
            String key = member.getKey();
            String reason = list.get(key);
            if (reason == null || !notified.add(key)) continue;
            String announcement = "Kicking " + member.getValue() + " for " + reason.replaceAll("\\p{Cntrl}", " ");
            connection.sendCommand("pc " + announcement.substring(0, Math.min(240, announcement.length())));
            pendingKick = key;
            nextCommand = tick + COMMAND_DELAY;
            break;
        }
    }
}
