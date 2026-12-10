package com.peter.peterutils.dungeons.fastleap;

/**
 * The five SkyBlock dungeon classes. HEALER is included for completeness
 * even though FastLeap's default phase map only targets the other four.
 * UNKNOWN is a fallback sentinel for detection failures, not a real class —
 * it should never be assignable as a phase target, hence SELECTABLE below.
 */
public enum DungeonClass {
    ARCHER,
    MAGE,
    TANK,
    BERSERK,
    HEALER,
    UNKNOWN;

    @Override
    public String toString() {
        return switch (this) {
            case ARCHER -> "Archer";
            case MAGE -> "Mage";
            case TANK -> "Tank";
            case BERSERK -> "Berserk";
            case HEALER -> "Healer";
            case UNKNOWN -> "Unknown";
        };
    }

    /**
     * The real, pickable classes — excludes UNKNOWN. Use this array (not
     * values()) anywhere the player chooses a target class, e.g. the config
     * screen's phase dropdowns, so UNKNOWN is never an option: picking it
     * would mean "target whichever party member detection failed to
     * classify," which can never match anyone on purpose.
     */
    public static final DungeonClass[] SELECTABLE = {ARCHER, MAGE, TANK, BERSERK, HEALER};

    /** Matches known class names in tab-list tags; unrecognized tags return UNKNOWN. */
    public static DungeonClass fromTag(String tag) {
        if (tag == null) return UNKNOWN;
        String t = tag.toLowerCase();
        if (t.contains("archer")) return ARCHER;
        if (t.contains("mage")) return MAGE;
        if (t.contains("tank")) return TANK;
        if (t.contains("berserk")) return BERSERK;
        if (t.contains("heal")) return HEALER;
        return UNKNOWN;
    }
}
