package com.peter.peterutils.f7.storm;

public final class StormWarningChecks {
    public static void main(String[] args) {
        for (String text : new String[]{"Storm is enraged", "STORM IS ENRAGED!", "§c§lStorm is enraged!",
            "⚠ Storm is enraged! ⚠", "Storm\u00a0is\u00a0enraged", "Storm\u200bis enraged", "Sto\u200brm is enraged"}) {
            check(StormEnrageWarning.matches(text), "warning is recognized despite formatting: " + text);
        }
        check(!StormEnrageWarning.matches(null), "cleared titles are harmless");
        for (String text : new String[]{"", "Storm Crushed", "Storm died at 33.45", "Party > player: Storm is enraged!",
            "[BOSS] Storm: I am enraged", "unrelated title"}) {
            check(!StormEnrageWarning.matches(text), "other alerts and chat are preserved: " + text);
        }
        System.out.println("Storm warning normalization and unrelated-message preservation checks passed.");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
