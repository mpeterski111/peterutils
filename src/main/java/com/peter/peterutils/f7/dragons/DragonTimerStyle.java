package com.peter.peterutils.f7.dragons;

import java.util.Locale;

/** Timer styles and formatting from NoammAddons WitherDragons. */
public enum DragonTimerStyle {
    MILLISECONDS("Milliseconds", "ms"), SECONDS("Seconds", "s"), TICKS("Ticks", "t");

    public final String label;
    private final String symbol;

    DragonTimerStyle(String label, String symbol) {
        this.label = label;
        this.symbol = symbol;
    }

    public String format(int ticks, boolean showSymbol) {
        String value = switch (this) {
            case MILLISECONDS -> Integer.toString(ticks * 50);
            case SECONDS -> String.format(Locale.ROOT, "%.1f", ticks / 20f);
            case TICKS -> Integer.toString(ticks);
        };
        return value + (showSymbol ? symbol : "");
    }
}
