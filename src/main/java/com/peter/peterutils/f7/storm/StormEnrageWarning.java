package com.peter.peterutils.f7.storm;

import java.text.Normalizer;
import java.util.regex.Pattern;

public final class StormEnrageWarning {
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-orx]");
    private static final Pattern INVISIBLE = Pattern.compile("\\p{Cf}");
    private static final Pattern WARNING = Pattern.compile(
        "[^\\p{L}\\p{N}]*storm\\s+is\\s+enraged[^\\p{L}\\p{N}]*",
        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CHARACTER_CLASS);

    private StormEnrageWarning() { }

    public static boolean matches(String text) {
        if (text == null) return false;
        String plain = FORMATTING.matcher(Normalizer.normalize(text, Normalizer.Form.NFKC)).replaceAll("");
        return WARNING.matcher(INVISIBLE.matcher(plain).replaceAll("")).matches()
            || WARNING.matcher(INVISIBLE.matcher(plain).replaceAll(" ")).matches();
    }
}
