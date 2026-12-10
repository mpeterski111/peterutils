package com.peter.peterutils.dungeons.fastleap;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import java.io.StringReader;
import java.util.regex.Pattern;

public final class FastLeapConfigChecks {
    public static void main(String[] args) {
        var saved = JsonParser.parseString(new Gson().toJson(new FastLeapConfig())).getAsJsonObject();
        check(saved.has("phaseRoleMap") && saved.get("phaseRoleMap").isJsonObject(), "phase roles survive JSON serialization");
        check(saved.has("phaseAdvanceTriggers") && saved.get("phaseAdvanceTriggers").isJsonObject(), "phase triggers survive serialization");
        var restored = FastLeapConfig.read(new StringReader(saved.toString()));
        check(restored.phaseRoleMap.size() == 6, "all configured phases survive round-trip");
        var invalid = FastLeapConfig.read(new StringReader(
            "{\"tabListClassRegex\":\"[\",\"phaseRoleMap\":{\"P1\":null},\"phaseAdvanceTriggers\":null}"));
        check(Pattern.compile(invalid.tabListClassRegex).matcher("").groupCount() >= 1, "invalid class regex recovers");
        check(invalid.phaseRoleMap.size() >= 6 && invalid.phaseRoleMap.get("P1") != null, "missing phase roles recover");
        check(invalid.phaseAdvanceTriggers != null, "missing triggers recover");
        var noGroup = FastLeapConfig.read(new StringReader("{\"tabListClassRegex\":\"Mage\"}"));
        check(Pattern.compile(noGroup.tabListClassRegex).matcher("").groupCount() >= 1, "patterns without a capture group recover");
        var custom = FastLeapConfig.read(new StringReader("{\"phaseRoleMap\":{\"P1\":\"TANK\"}}"));
        check(custom.phaseRoleMap.get("P1") == DungeonClass.TANK, "valid user-selected roles are preserved");
        custom.tabListClassRegex = "(";
        check(custom.classPattern().matcher("(Mage XX)").find(), "invalid live edits cannot crash the party tracker");
        System.out.println("FastLeap persistence, missing fields and class-pattern checks passed.");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
