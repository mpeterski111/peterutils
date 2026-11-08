package com.peter.peterutils.f7.terminaltimes;

import java.util.Locale;

final class TerminalSplitTiming {
    static final long UNKNOWN = Long.MIN_VALUE;

    private TerminalSplitTiming() { }

    static String split(long deviceStart, long previousCompletion, long now) {
        return seconds(deviceStart == UNKNOWN ? previousCompletion : deviceStart, now);
    }

    static String seconds(long start, long now) {
        if (start == UNKNOWN || now <= start) return null;
        return String.format(Locale.ROOT, "%.2f", (now - start) / 1_000_000_000.0);
    }
}
