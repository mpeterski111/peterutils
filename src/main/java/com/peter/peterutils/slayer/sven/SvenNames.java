package com.peter.peterutils.slayer.sven;

import java.util.Locale;
import java.util.regex.Pattern;

final class SvenNames {
    enum Chief {
        WARRIOR("Warrior"), RANGER("Ranger"), HOWLING("Howling"), EXPLOSIVE("Explosive");
        final String label;
        Chief(String label) { this.label = label; }
    }

    private static final Pattern FORMATTING = Pattern.compile("§.");
    private static final Pattern RANK = Pattern.compile("\\[[^\\]]*]");
    private static final Pattern OWNER = Pattern.compile(
        "(?i)(?:spawned by:?\\s+([a-z0-9_]{1,16})\\b|\\b([a-z0-9_]{1,16})(?:'s|')\\s+slayer boss\\b)");

    private SvenNames() { }

    static String clean(String text) {
        return text == null ? "" : FORMATTING.matcher(text).replaceAll("").replace('’', '\'');
    }

    static boolean boss(String text) {
        return clean(text).toLowerCase(Locale.ROOT).contains("packmaster soul");
    }

    static Chief chief(String text) {
        String name = clean(text).toLowerCase(Locale.ROOT);
        for (Chief chief : Chief.values()) {
            if (name.contains(chief.label.toLowerCase(Locale.ROOT) + " wolf")) return chief;
        }
        return null;
    }

    // Unknown ownership never counts as yours, even if this is the nearest fight.
    static int owner(String text, String player) {
        var match = OWNER.matcher(RANK.matcher(clean(text)).replaceAll("").trim());
        if (!match.find()) return 0;
        String owner = match.group(1) == null ? match.group(2) : match.group(1);
        return owner.equalsIgnoreCase(player) ? 1 : -1;
    }
}
