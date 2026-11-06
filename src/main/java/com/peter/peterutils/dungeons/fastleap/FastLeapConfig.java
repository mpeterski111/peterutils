package com.peter.peterutils.dungeons.fastleap;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;

/**
 * Config for the FastLeap module. Wire this into your existing Cloth Config
 * screen the same way TooltipPos/AutoGFS expose their settings. Fields are
 * plain and serializable so it should drop into whatever config persistence
 * (GSON, Cloth's own storage, etc.) PeterUtils already uses.
 */
public class FastLeapConfig {

    /** Master toggle for the whole module. */
    public boolean enabled = true;

    /** Show a confirmation after the target's leap-menu slot is clicked. */
    public boolean showLeapMessage = true;

    /**
     * When true, logs FastLeap's internal decisions (dungeon detection, phase
     * transitions, class detection, target resolution, menu/slot actions) via
     * PeterUtilsClient.LOGGER at info level, prefixed "[FastLeap]". Useful for
     * checking your tabListClassRegex/dungeonSidebarRegex/phaseAdvanceTriggers
     * are actually matching real game text without guessing blind.
     */
    public transient boolean debug = false;

    /**
     * Substring(s) used to identify Spirit Leap (or Infinileap, its reusable
     * counterpart with a 2s cooldown instead of being consumed on use) in the
     * player's hand. VERIFY against the real item's NBT display name / internal
     * id on your account. Left-click is only intercepted when the held item
     * name contains one of these.
     */
    public static final List<String> SPIRIT_LEAP_ITEM_NAMES = List.of("Spirit Leap", "Infinileap", "InfiniLeap");

    /**
     * Phase key -> DungeonClass to leap to. Defaults to what you described for M7:
     * P1 (Maxor) -> Berserk, P2 (Storm) -> Berserk, P3 (Goldor) -> Mage, P4 (Necron) -> Archer.
     * Exposed as a map so you can retarget per-floor/per-strategy without recompiling.
     */
    public Map<String, DungeonClass> phaseRoleMap = new LinkedHashMap<>() {{
        put("P0", DungeonClass.MAGE);
        put("P1", DungeonClass.BERSERK);
        put("P2", DungeonClass.BERSERK);
        put("P3", DungeonClass.ARCHER);
        put("P4", DungeonClass.ARCHER);
        put("P5", DungeonClass.ARCHER);
    }};

    /**
     * Chat substrings that advance the phase counter, in order. These are the
     * exact "[BOSS] X: ..." lines confirmed from a real run — matching on the
     * line's content after the "[BOSS] Name: " prefix, since your chat hook
     * likely already has the prefix stripped or available separately.
     * Using the END-of-phase line for each transition (fires once, right as
     * the boss dies / phase actually ends) rather than the next boss's START
     * line, so nothing advances early.
     */
    public Map<String, List<String>> phaseAdvanceTriggers = new LinkedHashMap<>() {{
        put("P1_TO_P2", new ArrayList<>(List.of("I'LL MAKE YOU REMEMBER MY DEATH")));
        put("P2_TO_P3", new ArrayList<>(List.of("At least my son died by your hands")));
        put("P3_TO_P4", new ArrayList<>(List.of("Necron, forgive me")));
        // P4_TO_P5 tracked for Master Mode's 5th phase (Wither King) even though
        // no leap role is assigned to it yet — see phaseRoleMap.
        put("P4_TO_P5", new ArrayList<>(List.of("The Catacombs... are no more")));
    }};

    /**
     * Regex used to pull a player's dungeon class out of their tab-list entry.
     * VERIFY: confirm the actual tag text Hypixel currently sends in the tab
     * list — this has changed across SkyBlock updates.
     */
    public String tabListClassRegex = "(?i)[\\[(]\\s*(Archer|Mage|Tank|Berserk|Healer)(?:\\s+[0-9IVXLCDM]+)?\\s*[\\])]";

    /**
     * Regex checked against the scoreboard sidebar (title) to decide whether
     * the player is currently inside a dungeon instance. FastLeap is fully
     * disabled outside this state, regardless of the enabled toggle.
     * VERIFY: confirm against your account's actual sidebar text.
     */
    public String dungeonSidebarRegex = "(?i)The\\s+Catacombs";

    /** GLFW keycode for manually cycling phase forward, as a backup/override. */
    public int manualPhaseAdvanceKeycode = -1; // unbound by default

    /** GLFW keycode to manually reset back to P1 (e.g. on party wipe / re-entry). */
    public int resetPhaseKeycode = -1; // unbound by default

    private static final com.google.gson.Gson GSON = new com.google.gson.GsonBuilder().setPrettyPrinting().create();
    private static final java.nio.file.Path FILE = net.fabricmc.loader.api.FabricLoader.getInstance()
        .getConfigDir().resolve("peterutils-fastleap.json");

    public static FastLeapConfig load() {
        try (java.io.Reader reader = java.nio.file.Files.newBufferedReader(FILE)) {
            FastLeapConfig config = GSON.fromJson(reader, FastLeapConfig.class);
            if (config != null) {
                if (config.phaseRoleMap == null) config.phaseRoleMap = new FastLeapConfig().phaseRoleMap;
                config.phaseRoleMap.putIfAbsent("P0", DungeonClass.MAGE);
                config.phaseRoleMap.putIfAbsent("P5", DungeonClass.ARCHER);
                return config;
            }
        } catch (Exception ignored) { }
        return new FastLeapConfig();
    }

    public void save() {
        try (java.io.Writer writer = java.nio.file.Files.newBufferedWriter(FILE)) {
            GSON.toJson(this, writer);
        } catch (Exception e) {
            com.peter.peterutils.PeterUtilsClient.LOGGER.error("Failed to save FastLeap config", e);
        }
    }
}
