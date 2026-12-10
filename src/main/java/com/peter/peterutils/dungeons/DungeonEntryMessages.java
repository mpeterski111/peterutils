package com.peter.peterutils.dungeons;

import java.util.regex.Pattern;

public final class DungeonEntryMessages {
    private static final Pattern ENTRY = Pattern.compile(
        "^(?:\\[[^]]+]\\s*)?[A-Za-z0-9_]{1,16} entered\\s+"
            + "[^\\r\\n]*\\bCatacombs"
            + "(?:, Floor [IVX]+| \\([FM]\\d+\\))?!$",
        Pattern.CASE_INSENSITIVE
    );

    private DungeonEntryMessages() { }

    public static boolean matches(String message) {
        if (message == null) return false;
        String clean = message.replaceAll("(?i)§[0-9a-fk-or]", "");
        for (String line : clean.split("\\R")) {
            String plain = line.strip().replaceAll("^-+\\s*|\\s*-+$", "").strip();
            if (ENTRY.matcher(plain).matches()) return true;
        }
        return false;
    }
}
