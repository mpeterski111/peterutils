package com.peter.peterutils.general.partykick;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/** Party membership events and explicitly requested rosters are the only sources of kick candidates. */
final class PartyKickSession {
    private static final String IGN = "[A-Za-z0-9_]{1,16}";
    private static final Pattern USERNAME = Pattern.compile(IGN);
    private static final Pattern MEMBERSHIP_CHANGE = Pattern.compile(
        "^(?:\\[[^]]+\\]\\s*)?(" + IGN + ") (joined|has joined|left|has left|was kicked from|"
            + "has been kicked from|was removed from|has been removed from) (?:the|your) party[.!]?$",
        Pattern.CASE_INSENSITIVE);
    private static final Pattern SELF_JOIN = Pattern.compile(
        "^you (?:have )?joined (the party|.+['’]s party)[.!]?$");
    private static final Pattern ROSTER_HEADER = Pattern.compile("^Party Members \\((\\d{1,3})\\)$");
    private static final Pattern ROSTER_ROW = Pattern.compile("^Party (Leader|Moderators?|Members):\\s*(.*)$");
    private static final Pattern BULLET_MEMBER = Pattern.compile("^[●•○◉]\\s*(?:\\[[^]]+\\]\\s*)?(" + IGN
        + ")(?:\\s+\\((Leader|Moderator)\\))?(?:\\s+\\[(?:Kick|Transfer)\\])*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern ROSTER_ACTIONS = Pattern.compile("\\[(?:Warp|Invite|Disband)\\](?:\\s+\\[(?:Warp|Invite|Disband)\\])*");
    private static final Pattern ROSTER_DIVIDER = Pattern.compile("-{34,}");
    private static final Pattern RANK = Pattern.compile("\\[[^]]+\\]");
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-or]");
    private static final int COMMAND_DELAY = 30;
    private static final int RATE_LIMIT_BACKOFF = 60;
    private static final int ROSTER_TIMEOUT = 100;

    private record KickCandidate(String name, boolean direct) { }

    private final LinkedHashMap<String, KickCandidate> queued = new LinkedHashMap<>();
    private final Set<String> observedJoins = new HashSet<>();
    private final Set<String> announced = new HashSet<>();
    private final Map<String, String> incomingRoster = new LinkedHashMap<>();
    private final Set<String> departedDuringScan = new HashSet<>();
    private String joinedParty;
    private String incomingLeader;
    private Map.Entry<String, KickCandidate> pendingKick;
    private boolean enabled = true;
    private boolean entryScanPending;
    private boolean manualScanPending;
    private boolean manualRoster;
    private int tick;
    private int nextCommand;
    private int rosterDeadline;
    private int expectedMembers;
    private int silentRosterUntil;
    private boolean sawSilentRosterHeader;

    void requestScan() {
        if (enabled) manualScanPending = true;
    }

    void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) cancelWork();
    }

    boolean allowMessage(String message, String localName, Map<String, String> list) {
        boolean hide = !message.isBlank();
        String local = localName.toLowerCase(Locale.ROOT);
        for (String line : message.split("\\R", -1)) {
            String plain = FORMATTING.matcher(line).replaceAll("").strip();
            hide &= isSilentRosterLine(plain);
            readLine(plain, local, list);
        }
        return !hide;
    }

    boolean allowDisplayedRoster(String message, String localName, Map<String, String> list) {
        if (tick >= rosterDeadline && tick >= silentRosterUntil) return true;
        String plain = FORMATTING.matcher(message).replaceAll("");
        if (notInParty(plain.strip().toLowerCase(Locale.ROOT))) {
            return allowMessage(message, localName, list);
        }
        // Chat mods can replace the server rows with a local, bulleted roster.
        if (plain.lines().map(String::strip).noneMatch(line -> ROSTER_HEADER.matcher(line).matches())
            || plain.lines().map(String::strip).noneMatch(line -> BULLET_MEMBER.matcher(line).matches())) return true;
        return allowMessage(message, localName, list);
    }

    private void readLine(String line, String local, Map<String, String> list) {
        String lower = line.toLowerCase(Locale.ROOT);
        if (lower.equals("woah slow down, you're doing that too fast!")) {
            nextCommand = Math.max(nextCommand, tick + RATE_LIMIT_BACKOFF);
            return;
        }
        if (notInParty(lower)) {
            boolean silent = tick < silentRosterUntil;
            resetParty();
            if (silent) {
                silentRosterUntil = tick + COMMAND_DELAY;
                sawSilentRosterHeader = true;
            }
            return;
        }
        if (lower.startsWith("you left the party") || lower.startsWith("you have left the party")
            || lower.startsWith("you have been kicked from the party") || lower.startsWith("you have been removed from the party")
            || lower.contains(" has disbanded the party") || lower.startsWith("the party was disbanded")
            || lower.startsWith("the party has been disbanded")) {
            resetParty();
            return;
        }

        var selfJoin = SELF_JOIN.matcher(lower);
        if (selfJoin.matches()) {
            String party = RANK.matcher(selfJoin.group(1)).replaceAll("").strip();
            if (!party.equals(joinedParty)) {
                resetParty();
                joinedParty = party;
                entryScanPending = enabled && !list.isEmpty();
                if (entryScanPending) nextCommand = Math.max(nextCommand, tick + COMMAND_DELAY);
            }
            return;
        }

        var membership = MEMBERSHIP_CHANGE.matcher(line);
        if (membership.matches()) {
            String name = membership.group(1);
            String key = name.toLowerCase(Locale.ROOT);
            if (membership.group(2).toLowerCase(Locale.ROOT).endsWith("joined")) {
                if (!key.equals(local) && observedJoins.add(key)) queue(key, new KickCandidate(name, false), list, false);
            } else if (key.equals(local)) {
                resetParty();
            } else {
                observedJoins.remove(key);
                announced.remove(key);
                queued.remove(key);
                if (pendingKick != null && pendingKick.getKey().equals(key)) pendingKick = null;
                if (tick < rosterDeadline) departedDuringScan.add(key);
            }
            return;
        }

        if (tick < rosterDeadline) readRosterLine(line, local, list);
    }

    private void readRosterLine(String line, String local, Map<String, String> list) {
        var header = ROSTER_HEADER.matcher(line);
        if (header.matches()) {
            incomingRoster.clear();
            incomingLeader = null;
            expectedMembers = Integer.parseInt(header.group(1));
            return;
        }
        if (expectedMembers == 0) return;

        var bullet = BULLET_MEMBER.matcher(line);
        if (bullet.matches()) {
            readMember(bullet.group(1), "Leader".equalsIgnoreCase(bullet.group(2)));
        } else {
            var row = ROSTER_ROW.matcher(line);
            if (!row.matches()) return;
            String names = RANK.matcher(row.group(2)).replaceAll("");
            boolean leader = row.group(1).equals("Leader");
            for (String name : names.split("[\\s●•○◉,]+")) {
                if (USERNAME.matcher(name).matches()) readMember(name, leader);
            }
        }
        if (incomingRoster.size() != expectedMembers || !incomingRoster.containsKey(local)) return;

        for (var member : incomingRoster.entrySet()) {
            String key = member.getKey();
            if (!key.equals(local) && !departedDuringScan.contains(key)) {
                var candidate = new KickCandidate(member.getValue(), manualRoster && local.equals(incomingLeader));
                queue(key, candidate, list, manualRoster);
            }
        }
        finishScan();
    }

    private void readMember(String name, boolean leader) {
        String key = name.toLowerCase(Locale.ROOT);
        incomingRoster.put(key, name);
        if (leader) incomingLeader = key;
    }

    private void queue(String key, KickCandidate candidate, Map<String, String> list, boolean manual) {
        if (!enabled || !list.containsKey(key)) return;
        if (manual) queued.put(key, candidate);
        else if (!announced.contains(key)) queued.putIfAbsent(key, candidate);
    }

    private boolean isSilentRosterLine(String line) {
        if (tick >= silentRosterUntil) return false;
        if (ROSTER_HEADER.matcher(line).matches()) {
            sawSilentRosterHeader = true;
            return true;
        }
        if (ROSTER_DIVIDER.matcher(line).matches()) {
            if (sawSilentRosterHeader) {
                silentRosterUntil = 0;
                finishScan();
            }
            return true;
        }
        return line.isEmpty() || notInParty(line.toLowerCase(Locale.ROOT))
            || (sawSilentRosterHeader && (ROSTER_ROW.matcher(line).matches() || BULLET_MEMBER.matcher(line).matches()
                || ROSTER_ACTIONS.matcher(line).matches()));
    }

    private static boolean notInParty(String lower) {
        return lower.startsWith("you are not in a party") || lower.startsWith("you are not currently in a party");
    }

    private void finishScan() {
        rosterDeadline = 0;
        expectedMembers = 0;
        manualRoster = false;
        incomingLeader = null;
        incomingRoster.clear();
        departedDuringScan.clear();
    }

    private void resetParty() {
        joinedParty = null;
        observedJoins.clear();
        announced.clear();
        cancelWork();
    }

    private void cancelWork() {
        entryScanPending = manualScanPending = false;
        pendingKick = null;
        queued.clear();
        silentRosterUntil = 0;
        finishScan();
    }

    void tick(Map<String, String> list, Consumer<String> sendCommand) {
        tick++;
        if (!enabled) return;
        if (rosterDeadline != 0 && tick >= rosterDeadline) finishScan();
        if (tick < nextCommand) return;

        if (pendingKick != null) {
            var kick = pendingKick;
            pendingKick = null;
            if (list.containsKey(kick.getKey())) {
                KickCandidate candidate = kick.getValue();
                sendCommand.accept((candidate.direct() ? "party kick " : "pc !k ") + candidate.name());
                nextCommand = tick + COMMAND_DELAY;
                return;
            }
        }

        if (rosterDeadline == 0 && (entryScanPending || manualScanPending)) {
            boolean manual = manualScanPending;
            entryScanPending = manualScanPending = false;
            if (manual || !list.isEmpty()) {
                manualRoster = manual;
                rosterDeadline = tick + ROSTER_TIMEOUT;
                silentRosterUntil = rosterDeadline;
                sawSilentRosterHeader = false;
                sendCommand.accept("party list");
                nextCommand = tick + COMMAND_DELAY;
                return;
            }
        }

        if (manualRoster) return;
        while (!queued.isEmpty()) {
            var member = queued.pollFirstEntry();
            String reason = list.get(member.getKey());
            if (reason == null) continue;
            String announcement = "Kicking " + member.getValue().name() + " for " + reason.replaceAll("\\p{Cntrl}", " ");
            announced.add(member.getKey());
            pendingKick = member;
            sendCommand.accept("pc " + announcement.substring(0, Math.min(240, announcement.length())));
            nextCommand = tick + COMMAND_DELAY;
            return;
        }
    }
}
