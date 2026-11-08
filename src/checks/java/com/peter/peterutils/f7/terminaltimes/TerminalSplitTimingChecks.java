package com.peter.peterutils.f7.terminaltimes;

import static com.peter.peterutils.f7.terminaltimes.TerminalSplitTiming.UNKNOWN;

public final class TerminalSplitTimingChecks {
    public static void main(String[] args) {
        long now = 100_000_000_000L;
        long phase = now - 28_450_000_000L;
        long simonSays = now - 16_450_000_000L;
        check("16.45".equals(TerminalSplitTiming.split(simonSays, phase, now)), "device time should use its start press");
        check("16.45".equals(TerminalSplitTiming.split(simonSays, UNKNOWN, now)), "missing phase should not erase device time");
        check("28.45".equals(TerminalSplitTiming.seconds(phase, now)), "total should use the phase start");
        check("28.45".equals(TerminalSplitTiming.split(UNKNOWN, phase, now)), "ordinary splits use their existing baseline");
        check(TerminalSplitTiming.split(UNKNOWN, UNKNOWN, now) == null, "missing first split should not display zero");
        check(TerminalSplitTiming.seconds(now, now) == null, "completion cannot be its own start");
        System.out.println("Terminal timing regression checks passed.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
