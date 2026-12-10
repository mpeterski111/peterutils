package com.peter.peterutils.general.autoclicker;

import java.io.StringReader;

public final class AutoclickerConfigChecks {
    public static void main(String[] args) {
        var legacy = read("{\"cps\":17,\"showCpsCounter\":true}");
        check(legacy.minCps == 17 && legacy.maxCps == 17, "legacy fixed CPS survives migration");
        check(legacy.showCpsCounter && legacy.cpsCounterStyle == AutoclickerConfig.CpsCounterStyle.CPS_PREFIX,
            "legacy visible CPS counter survives migration");
        var modern = read("{\"cps\":19,\"minCps\":4,\"maxCps\":7,\"cpsCounterStyle\":\"NUMBER_ONLY\"}");
        check(modern.minCps == 4 && modern.maxCps == 7, "modern ranges take priority over legacy CPS");
        check(modern.cpsCounterStyle == AutoclickerConfig.CpsCounterStyle.NUMBER_ONLY, "explicit counter style is preserved");
        var whitelist = read("{\"limitItems\":true,\"itemWhitelist\":\"DIAMOND_SWORD, minecraft:stone\"}");
        check(whitelist.favouriteItems && whitelist.favouriteItemsLeft.contains("minecraft:diamond_sword")
            && whitelist.favouriteItemsRight.isEmpty(), "legacy item filters migrate into the left whitelist");
        var lists = read("{\"rightMinCps\":30,\"rightMaxCps\":2,\"favouriteItemsLeft\":[null,\" X \",\"X\"],\"favouriteItemsRight\":null}");
        check(lists.rightMinCps == 2 && lists.rightMaxCps == 20 && lists.favouriteItemsLeft.size() == 1
            && lists.favouriteItemsRight.isEmpty(), "right CPS and malformed favourite lists normalize");
        var invalid = read("{\"minCps\":99,\"maxCps\":-10,\"mode\":\"unknown\"}");
        check(invalid.minCps == 1 && invalid.maxCps == 20, "out-of-range and reversed CPS values normalize");
        check(invalid.mode == AutoclickerConfig.RandomizationMode.NORMAL, "unknown randomization mode is safe");
        for (var mode : AutoclickerConfig.RandomizationMode.values()) {
            modern.mode = mode;
            for (int attempt = 0; attempt < 2000; attempt++) {
                double cps = modern.randomCps();
                check(cps >= 1 && cps <= 20, "random CPS remains within the supported bounds");
                if (mode == AutoclickerConfig.RandomizationMode.NORMAL) check(cps >= 4 && cps <= 7, "normal mode respects its range");
            }
        }
        System.out.println("Autoclicker migration, counter migration and randomized CPS checks passed.");
    }

    private static AutoclickerConfig read(String json) {
        return AutoclickerConfig.read(new StringReader(json));
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
