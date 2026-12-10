package com.peter.peterutils.slayer.miniboss;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

final class MinibossNames {
    enum Family { ZOMBIE, SPIDER, WOLF, ENDERMAN, BLAZE, UNKNOWN }
    private record Name(String text, Family family) { }
    private static final Pattern FORMATTING = Pattern.compile("§.");
    private static final Pattern LEVEL = Pattern.compile("^\\[Lv\\d+]\\s*");
    private static final Pattern HEALTH = Pattern.compile("^(?:[0-9.,]+[kmb]?)(?:/[0-9.,]+[kmb]?)?\\s*[❤♥].*$", Pattern.CASE_INSENSITIVE);
    private static final List<Name> NAMES = List.of(
        new Name("Revenant Sycophant", Family.ZOMBIE), new Name("Revenant Champion", Family.ZOMBIE),
        new Name("Deformed Revenant", Family.ZOMBIE), new Name("Atoned Champion", Family.ZOMBIE),
        new Name("Atoned Revenant", Family.ZOMBIE), new Name("Tarantula Vermin", Family.SPIDER),
        new Name("Tarantula Beast", Family.SPIDER), new Name("Mutant Tarantula", Family.SPIDER),
        new Name("Primordial Jockey", Family.SPIDER), new Name("Primordial Viscount", Family.SPIDER),
        new Name("Pack Enforcer", Family.WOLF), new Name("Sven Follower", Family.WOLF),
        new Name("Sven Alpha", Family.WOLF), new Name("Voidling Devotee", Family.ENDERMAN),
        new Name("Voidling Radical", Family.ENDERMAN), new Name("Voidcrazed Maniac", Family.ENDERMAN),
        new Name("Flare Demon", Family.BLAZE), new Name("Kindleheart Demon", Family.BLAZE),
        new Name("Burningsoul Demon", Family.BLAZE));

    private MinibossNames() { }

    static Family classify(String text) {
        if (text == null) return null;
        String clean = FORMATTING.matcher(text).replaceAll("").strip();
        // New minis can also identify themselves with Hypixel's separate category tag.
        if (clean.equals("SLAYER MINIBOSS")) return Family.UNKNOWN;
        clean = LEVEL.matcher(clean).replaceFirst("");
        for (Name name : NAMES) {
            if (clean.equals(name.text)) return name.family;
            if (clean.startsWith(name.text + " ") && HEALTH.matcher(clean.substring(name.text.length()).strip()).matches())
                return name.family;
        }
        return null;
    }

    static boolean skyblock(String title) {
        return title != null && FORMATTING.matcher(title).replaceAll("").toUpperCase(Locale.ROOT).contains("SKYBLOCK");
    }
}
