package com.peter.peterutils.dungeons.fastleap;

import com.peter.peterutils.PeterUtilsClient;
import net.minecraft.client.Minecraft; // was: net.minecraft.client.MinecraftClient — confirmed via your ScoreboardLayoutScreen.java already using Minecraft.getInstance()
import net.minecraft.client.multiplayer.PlayerInfo; // was: client.network.PlayerListEntry
import net.minecraft.network.chat.Component; // was: text.Text
import net.minecraft.world.scores.DisplaySlot; // was: scoreboard.ScoreboardDisplaySlot
import net.minecraft.world.scores.Objective; // was: scoreboard.ScoreboardObjective
import net.minecraft.world.scores.Scoreboard; // was: scoreboard.Scoreboard (package moved)

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tracks three pieces of state:
 *  1. Whether the player is currently inside a dungeon instance at all.
 *  2. Which party member is playing which DungeonClass (from the tab list).
 *  3. What phase of the boss fight we're currently in (from chat text).
 *
 * Call {@link #refreshState(Minecraft)} periodically (e.g. once a second
 * on client tick, not every tick) and feed chat lines into
 * {@link #onGameMessage(String)} from your existing chat-listener mixin
 * (the same hook point AutoSS already uses for message parsing).
 */
public class PartyRoleTracker {

    private final FastLeapConfig config;
    private final Map<String, DungeonClass> nameToClass = new LinkedHashMap<>();
    private final Map<String, DungeonClass> sidebarRoles = new LinkedHashMap<>();
    private final java.util.Set<String> loggedNoMatch = new java.util.HashSet<>();
    private String currentPhase = "P1";
    private static final long CORE_LEAP_DELAY_NANOS = 3_000_000_000L;
    private long coreOpenedAt;
    private boolean bossStarted;
    private static final Pattern DUNGEON_ENTRY = Pattern.compile(
        "^(?:\\[[^]]+]\\s+)?\\S+ entered (?:The )?Catacombs(?: \\([^)]*\\))?!$", Pattern.CASE_INSENSITIVE);
    private boolean inDungeon = false;
    private boolean masterSeven;
    private static final Pattern MASTER_SEVEN = Pattern.compile("The\\s+Catacombs\\s*\\(M7\\)", Pattern.CASE_INSENSITIVE);
    private net.minecraft.client.multiplayer.ClientLevel trackedLevel;

    public PartyRoleTracker(FastLeapConfig config) {
        this.config = config;
    }

    public boolean isInDungeon() {
        return inDungeon;
    }

    public boolean isMasterSeven(Minecraft client) {
        return masterSeven && client.level != null && trackedLevel == client.level;
    }

    public boolean isBossStarted() {
        return bossStarted;
    }

    public void resetPhase() {
        if (config.debug && !"P1".equals(currentPhase)) {
            debug("phase reset -> P1 (was " + currentPhase + ")");
        }
        currentPhase = "P1";
        coreOpenedAt = 0;
        bossStarted = false;
    }

    public void advancePhase() {
        String from = currentPhase;
        currentPhase = switch (currentPhase) {
            case "P0" -> "P1";
            case "P1" -> "P2";
            case "P2" -> "P3";
            case "P3" -> "P4";
            case "P4" -> "P5";
            default -> "P5";
        };
        debug("phase advanced " + from + " -> " + currentPhase);
    }

    public String getCurrentPhase() {
        // Keep the Goldor leap target available while entering core. No client-thread sleep.
        if ("P4".equals(currentPhase) && coreOpenedAt != 0
            && System.nanoTime() - coreOpenedAt < CORE_LEAP_DELAY_NANOS) return "P3";
        return currentPhase;
    }

    public DungeonClass getTargetClassForCurrentPhase() {
        return config.phaseRoleMap.getOrDefault(getCurrentPhase(), DungeonClass.UNKNOWN);
    }

    /**
     * Refreshes both the dungeon-instance flag and the tab-list class map.
     * Cheap but avoid calling every render tick; once per second (a counter
     * in your existing client tick handler) is plenty since neither changes
     * that fast.
     */
    public void refreshState(Minecraft client) {
        if (trackedLevel != client.level) {
            trackedLevel = client.level;
            masterSeven = false;
            nameToClass.clear(); sidebarRoles.clear();
            resetPhase();
        }
        // UNCONFIRMED: `level` (was Yarn's `world`) and `getConnection()` (was
        // `getNetworkHandler()`) are best-guess Mojang names, not directly confirmed.
        if (client.player == null || client.level == null || client.getConnection() == null) {
            inDungeon = false;
            nameToClass.clear(); sidebarRoles.clear();
            resetPhase();
            return;
        }

        refreshDungeonFlag(client);
        if (!inDungeon) {
            // A sidebar refresh can briefly omit the location. Reset on world changes,
            // not on a missing scoreboard line in the middle of a boss phase.
            return;
        }

        // M7 moves the party from Necron's arena down into the Wither King
        // arena for P5. Chat can be hidden, reformatted, or arrive while the
        // client is changing screens, so do not rely solely on Necron's final
        // dialogue to select the configured Dragons target.
        int trackedPhase = Integer.parseInt(currentPhase.substring(1));
        if (bossStarted && trackedPhase >= 3 && trackedPhase < 5 && client.player.getY() < 45.0) {
            currentPhase = "P5";
            coreOpenedAt = 0;
            debug("P5 dragons arena detected from player height");
            chatDebug(client, "phase -> P5 (Dragons arena detected)");
        }

        refreshRoles(client);
    }

    private void refreshDungeonFlag(Minecraft client) {
        Scoreboard scoreboard = client.level.getScoreboard();
        // VERIFY: getDisplayObjective is the standard Mojang name for this accessor
        // (was: getObjectiveForSlot on Yarn); not directly confirmed for your build.
        Objective sidebar = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (sidebar == null) {
            inDungeon = false;
            return;
        }

        // The sidebar TITLE is just "SKYBLOCK" — it never contains "Catacombs"/
        // "dungeon". The dungeon name lives in one of the body lines instead
        // (e.g. "The Catacombs (F7)"), confirmed from a real screenshot. So we
        // must check every line's text, not just the title.
        //
        // Scoreboard#listPlayerScores(Objective) returns the ScoreHolders
        // currently scored on this objective; each holder's name IS the line
        // text (Hypixel encodes sidebar lines as fake score-holder names, one
        // per line, since vanilla scoreboards don't otherwise support rich
        // per-line text). VERIFY: listPlayerScores is the standard Mojang
        // rename for this accessor — not directly confirmed for your build,
        // but is the documented replacement for Yarn's
        // Scoreboard#getScoreHolders() + per-holder score lookup pattern.
        Pattern regex = Pattern.compile("The\\s+Catacombs", Pattern.CASE_INSENSITIVE);
        boolean found = regex.matcher(sidebar.getDisplayName().getString()).find();
        if (found) masterSeven |= MASTER_SEVEN.matcher(sidebar.getDisplayName().getString()).find();
        StringBuilder linesForDebug = config.debug ? new StringBuilder() : null;

        if (!found) {
            for (var holder : scoreboard.listPlayerScores(sidebar)) {
                // Confirmed from live debug output: owner() is an invisible,
                // single-character legacy uniqueness string (e.g. "§t", "§h") with
                // no visible text, and display() is null for these entries. This is
                // the classic Hypixel scoreboard trick: the fake "player" name is
                // invisible, and the actual visible line text lives on a PlayerTeam's
                // prefix/suffix for that entry instead. Scoreboard#getPlayersTeam(String)
                // and PlayerTeam#getPlayerPrefix()/getPlayerSuffix() are long-standing
                // Mojang-mapped names (unchanged across Yarn/Mojang historically), so
                // higher confidence than the owner()/display() guess was.
                String ownerName = holder.owner();
                if (ownerName == null) continue;

                var team = scoreboard.getPlayersTeam(ownerName);
                String lineText;
                if (team != null) {
                    String prefix = team.getPlayerPrefix() != null ? team.getPlayerPrefix().getString() : "";
                    String suffix = team.getPlayerSuffix() != null ? team.getPlayerSuffix().getString() : "";
                    String entryText = holder.display() != null ? holder.display().getString() : ownerName;
                    lineText = prefix + entryText + suffix;
                    // Legacy score owners can be invisible uniqueness markers.
                    String teamText = (prefix + suffix).replaceAll("(?i)\\u00A7[0-9A-FK-OR]", "");
                    if (regex.matcher(teamText).find()) {
                        masterSeven |= MASTER_SEVEN.matcher(teamText).find();
                        found = true;
                        break;
                    }
                } else {
                    // No team — fall back to whatever owner()/display() give us,
                    // in case some lines aren't team-backed.
                    lineText = holder.display() != null ? holder.display().getString() : ownerName;
                }

                String plain = lineText.replaceAll("(?i)\u00A7[0-9A-FK-OR]", "");
                if (linesForDebug != null) linesForDebug.append("line=\"").append(plain).append("\" ");
                if (regex.matcher(plain).find()) {
                    masterSeven |= MASTER_SEVEN.matcher(plain).find();
                    found = true;
                    break;
                }
            }
        }

        boolean wasInDungeon = inDungeon;
        inDungeon = found;
        if (inDungeon != wasInDungeon) {
            debug("dungeon flag " + wasInDungeon + " -> " + inDungeon
                + (linesForDebug != null ? " (lines: " + linesForDebug + ")" : ""));
            chatDebug(client, "dungeon flag " + wasInDungeon + " -> " + inDungeon);
        }
    }

    private void debug(String message) {
        if (config.debug) {
            PeterUtilsClient.LOGGER.info("[FastLeap] " + message);
        }
    }

    /** Same as debug(), but also sends to chat so you don't need to check the log file. */
    private void chatDebug(Minecraft client, String message) {
        if (config.debug && client.player != null) {
            client.player.sendSystemMessage(Component.literal("§b[FastLeap] §7" + message));
        }
    }

    private void refreshRoles(Minecraft client) {
        if (client.player == null || client.getConnection() == null) return;

        Pattern pattern = Pattern.compile(config.tabListClassRegex);
        Scoreboard scoreboard = client.level.getScoreboard();

        // getOnlinePlayers() confirmed working (not flagged in any of your build logs).
        for (PlayerInfo entry : client.getConnection().getOnlinePlayers()) {
            Component displayName = entry.getTabListDisplayName(); // was: entry.getDisplayName()
            // CONFIRMED via IntelliJ: GameProfile is now a Java record
            // (UUID id, String name, PropertyMap properties) — `.name()` is the real
            // record accessor, replacing the old getName() method.
            String ign = entry.getProfile().name();
            String raw = displayName != null ? displayName.getString() : ign;

            // Same pattern confirmed for the sidebar: Hypixel likely attaches the
            // class/level tag via this player's scoreboard TEAM prefix/suffix
            // rather than embedding it in the raw tab-list display name itself.
            // Append team prefix+suffix so the class tag is actually present in
            // the text we regex against, whether or not it's also in raw.
            var team = scoreboard.getPlayersTeam(ign);
            if (team != null) {
                String prefix = team.getPlayerPrefix() != null ? team.getPlayerPrefix().getString() : "";
                String suffix = team.getPlayerSuffix() != null ? team.getPlayerSuffix().getString() : "";
                // A display name may contain only rank/IGN while the team suffix
                // still carries the class. Do not discard team text in that case.
                raw = prefix + raw + suffix;
            }

            String plain = raw.replaceAll("(?i)\\u00A7[0-9A-FK-OR]", "");
            Matcher m = pattern.matcher(plain);
            if (m.find()) {
                // Hypixel can use fake profile names (e.g. "11") for tab rows.
                // Read the actual IGN immediately before the displayed class instead.
                String beforeClass = plain.substring(0, m.start()).replaceAll("\\[[^]]*]", " ").trim();
                Matcher visibleName = Pattern.compile("([A-Za-z0-9_]{1,16})\\s*$").matcher(beforeClass);
                if (visibleName.find()) ign = visibleName.group(1);
                else {
                    String afterClass = plain.substring(m.end()).replaceAll("\\[[^]]*]", " ").trim();
                    Matcher followingName = Pattern.compile("^([A-Za-z0-9_]{1,16})(?:\\s|$)").matcher(afterClass);
                    if (followingName.find()) ign = followingName.group(1);
                    else if (!ign.matches("[A-Za-z0-9_]{3,16}") || ign.matches("\\d+")) continue;
                }
                DungeonClass cls = DungeonClass.fromTag(m.group(1));
                if (nameToClass.get(ign) != cls) {
                    debug("class detected: " + ign + " -> " + cls + " (matched text: \"" + raw + "\")");
                    chatDebug(client, "class detected: " + ign + " -> " + cls);
                }
                nameToClass.put(ign, cls);
                loggedNoMatch.remove(ign); // so a later regression logs again
            } else if (config.debug && loggedNoMatch.add(ign)) {
                // Only log the first time we fail to match a given IGN, not every
                // tick — avoids flooding chat/log once things are otherwise working.
                debug("no class match for " + ign + " (checked text: \"" + raw + "\")");
                chatDebug(client, "no class match for " + ign + " (checked: \"" + raw + "\")");
            }
        }
        // Dungeon sidebar identifies party members directly: [B] IGN, [A] IGN, etc.
        // Prefer these explicit markers over synthetic tab-list profile names.
        Objective sidebar = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (sidebar != null) {
            for (var score : scoreboard.listPlayerScores(sidebar)) {
                String owner = score.owner();
                if (owner == null) continue;
                String display = score.display() != null ? score.display().getString() : owner;
                var team = scoreboard.getPlayersTeam(owner);
                if (team != null) {
                    String prefix = team.getPlayerPrefix().getString();
                    String suffix = team.getPlayerSuffix().getString();
                    recordSidebarRole(prefix + display + suffix);
                    // Some score owners are invisible uniqueness markers embedded between words.
                    recordSidebarRole(prefix + suffix);
                } else recordSidebarRole(display);
            }
        }
    }

    private void recordSidebarRole(String text) {
        String plain = text.replaceAll("(?i)\\u00a7.", "");
        Matcher member = Pattern.compile("(?i)\\[([ATMBH])]\\s*(?:\\[[^]]+]\\s*)?([A-Za-z0-9_]{1,16})(?![A-Za-z0-9_])").matcher(plain);
        if (!member.find()) return;
        DungeonClass role = switch (member.group(1).toUpperCase(java.util.Locale.ROOT)) {
            case "A" -> DungeonClass.ARCHER;
            case "T" -> DungeonClass.TANK;
            case "M" -> DungeonClass.MAGE;
            case "B" -> DungeonClass.BERSERK;
            case "H" -> DungeonClass.HEALER;
            default -> DungeonClass.UNKNOWN;
        };
        String ign = member.group(2);
        // Replace casing variants so stale tab data cannot win the lookup.
        nameToClass.keySet().removeIf(name -> name.equalsIgnoreCase(ign));
        nameToClass.put(ign, role);
        sidebarRoles.put(ign, role);
    }

    /**
     * Feed every chat/actionbar line here (dedupe/rate-limit upstream if your
     * existing message hook doesn't already). Advances phase when a configured
     * trigger substring is seen, in order, so a stray match out of sequence
     * doesn't skip a phase.
     */
    public void onGameMessage(String message) {
        if (message == null) return;
        message = message.replaceAll("(?i)\\u00A7[0-9A-FK-OR]", "").trim();
        if (DUNGEON_ENTRY.matcher(message).matches()
            || message.startsWith("[NPC] Mort:") || message.startsWith("Mort:")) {
            refreshState(Minecraft.getInstance());
            if (inDungeon && !bossStarted) currentPhase = "P0";
            return;
        }
        String normalizedMessage = normalizeTriggerText(message);
        if (normalizedMessage.contains("the catacombs are no more")) {
            refreshState(Minecraft.getInstance());
            bossStarted = true;
            currentPhase = "P5";
            return;
        }
        if (message.equalsIgnoreCase("The Core entrance is opening!")) {
            refreshState(Minecraft.getInstance());
            if (inDungeon && !"P5".equals(currentPhase)) {
                // Duplicate chat delivery must not extend the grace period.
                if (coreOpenedAt == 0) coreOpenedAt = System.nanoTime();
                currentPhase = "P4";
            }
            return;
        }
        if (!message.startsWith("[BOSS] ")) return;
        refreshState(Minecraft.getInstance());
        // Boss packets can precede the scoreboard update at a phase transition.

        // Identify the current boss directly, even if an earlier transition was missed.
        int phase = Integer.parseInt(currentPhase.substring(1));
        int detected = message.startsWith("[BOSS] Maxor:") ? 1
            : message.startsWith("[BOSS] Storm:") ? 2
            : message.startsWith("[BOSS] Goldor:") ? 3
            : message.startsWith("[BOSS] Necron:") ? 4
            : message.startsWith("[BOSS] Wither King:") ? 5 : 0;
        if (detected > 0) bossStarted = true;
        if (detected > phase) currentPhase = "P" + detected;
        for (int from = 4; from >= 1; from--) {
            if (Integer.parseInt(currentPhase.substring(1)) <= from) {
                matchAndAdvance(message, "P" + from + "_TO_P" + (from + 1), "P" + (from + 1));
            }
        }
    }

    private void matchAndAdvance(String message, String triggerKey, String nextPhase) {
        String normalizedMessage = normalizeTriggerText(message);
        for (String trigger : config.phaseAdvanceTriggers.getOrDefault(triggerKey, java.util.List.of())) {
            // Boss dialogue sometimes swaps "..." for a Unicode ellipsis.
            if (normalizedMessage.contains(normalizeTriggerText(trigger))) {
                debug("phase trigger matched (\"" + trigger + "\") — " + currentPhase + " -> " + nextPhase);
                currentPhase = nextPhase;
                return;
            }
        }
    }

    private static String normalizeTriggerText(String text) {
        return text.toLowerCase(java.util.Locale.ROOT)
            .replaceAll("[^a-z0-9]+", " ")
            .trim()
            .replaceAll("\\s+", " ");
    }

    /** Returns the IGN currently assigned to the given class, or null if unknown. */
    public String getPlayerForClass(DungeonClass cls) {
        Minecraft client = Minecraft.getInstance();
        for (Map.Entry<String, DungeonClass> e : sidebarRoles.entrySet()) {
            if (e.getValue() == cls && (client.player == null
                || !e.getKey().equalsIgnoreCase(client.player.getName().getString()))) return e.getKey();
        }
        for (Map.Entry<String, DungeonClass> e : nameToClass.entrySet()) {
            if (e.getValue() == cls && (client.player == null
                || !e.getKey().equalsIgnoreCase(client.player.getName().getString()))) return e.getKey();
        }
        return null;
    }

    /** IGN of the party member FastLeap should target right now, or null. */
    public String getCurrentTargetIgn() {
        return getPlayerForClass(getTargetClassForCurrentPhase());
    }

    public String describeRoles() {
        return nameToClass.isEmpty() ? "none detected" : nameToClass.toString();
    }

    public boolean localPlayerHasTargetClass() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return false;
        return nameToClass.entrySet().stream().anyMatch(entry ->
            entry.getKey().equalsIgnoreCase(client.player.getName().getString())
                && entry.getValue() == getTargetClassForCurrentPhase());
    }
}

