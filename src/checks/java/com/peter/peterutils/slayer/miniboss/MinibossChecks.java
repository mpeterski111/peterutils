package com.peter.peterutils.slayer.miniboss;

import com.google.gson.Gson;
import java.util.List;

public final class MinibossChecks {
    public static void main(String[] args) {
        names(MinibossNames.Family.ZOMBIE, "Revenant Sycophant", "Revenant Champion", "Deformed Revenant", "Atoned Champion", "Atoned Revenant");
        names(MinibossNames.Family.SPIDER, "Tarantula Vermin", "Tarantula Beast", "Mutant Tarantula", "Primordial Jockey", "Primordial Viscount");
        names(MinibossNames.Family.WOLF, "Pack Enforcer", "Sven Follower", "Sven Alpha");
        names(MinibossNames.Family.ENDERMAN, "Voidling Devotee", "Voidling Radical", "Voidcrazed Maniac");
        names(MinibossNames.Family.BLAZE, "Flare Demon", "Kindleheart Demon", "Burningsoul Demon");
        check(MinibossNames.classify("§cSLAYER MINIBOSS") == MinibossNames.Family.UNKNOWN, "server category supports new minis");
        for (String text : List.of("", "Wolf", "Restless Spirit", "Ranger Wolf", "Packmaster Soul", "Sven Packmaster", "Voidgloom Seraph",
            "[MVP+] Sven Alpha", "Sven Alpha's Pet", "Defeat Sven Alpha", "Sven Alpha hello", "SLAYER BOSS"))
            check(MinibossNames.classify(text) == null, "ignore unrelated label: " + text);
        check(MinibossNames.classify(null) == null, "unnamed entity");
        check(MinibossNames.skyblock("§bSKYBLOCK"), "formatted sidebar");
        check(!MinibossNames.skyblock("BED WARS") && !MinibossNames.skyblock(null), "inactive outside skyblock");

        var body = new MinibossAssociation.Body(5, 0, 0, 0, 0.9);
        check(MinibossAssociation.body(0, 1.4, 0, List.of(body)) == 5, "floating tag finds body");
        check(MinibossAssociation.body(10, 1.4, 0, List.of(body)) == -1, "distant mob ignored");
        check(MinibossAssociation.body(0, 8, 0, List.of(body)) == -1, "wrong elevation ignored");
        check(MinibossAssociation.body(0, -2, 0, List.of(body)) == -1, "tag below mob ignored");
        check(MinibossAssociation.body(0, 1.4, 0, List.of(body, new MinibossAssociation.Body(6, 0.05, 0, 0, 0.9))) == -1,
            "overlapping bodies do not select a random mob");
        check(MinibossAssociation.body(0, 1.4, 0, List.of()) == -1, "removed body clears selection");
        check(MinibossAssociation.body(Double.NaN, 1.4, 0, List.of(body)) == -1, "invalid metadata");

        var config = new Gson().fromJson("{\"style\":null,\"range\":999,\"fillOpacity\":-2,\"lineWidth\":0,\"colorRgb\":-1}", MinibossConfig.class);
        config.normalize();
        check("Outline".equals(config.style) && config.range == 128 && config.fillOpacity == 0 && config.lineWidth == 1
            && config.colorRgb == 0xFFFFFF, "config bounds and fallback");
        config.range = Double.NaN;
        config.fillOpacity = Double.POSITIVE_INFINITY;
        config.normalize();
        check(config.range == 64 && config.fillOpacity == 25, "nonfinite config fallback");
        System.out.println("Slayer miniboss name, body association and configuration checks passed.");
    }

    private static void names(MinibossNames.Family family, String... names) {
        for (String name : names) {
            check(MinibossNames.classify(name) == family, name);
            check(MinibossNames.classify("§8[Lv238] §c" + name + " §a480k§c❤") == family, "formatted health: " + name);
            check(MinibossNames.classify("[Lv238] " + name + " 1.2M/8M♥") == family, "changing health: " + name);
        }
    }

    private static void check(boolean valid, String message) { if (!valid) throw new AssertionError(message); }
}
