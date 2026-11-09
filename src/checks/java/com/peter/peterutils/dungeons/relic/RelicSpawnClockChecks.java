package com.peter.peterutils.dungeons.relic;

public final class RelicSpawnClockChecks {
    public static void main(String[] args) {
        var clock = new RelicSpawnClock();
        clock.start(61, 0);
        for (int i = 1; i <= 20; i++) clock.tick(i * 50_000_000L);
        clock.start(61, 1_010_000_000L);
        check(clock.visible() && clock.remaining() == 41, "repeated death sound must not restart the timer");
        check(clock.remainingMillis(1_010_000_000L) == 2040, "interpolate milliseconds from the last server tick");
        check(clock.remainingMillis(1_200_000_000L) == 2001, "do not count through a missing server tick");
        clock.spawned();
        check(!clock.visible(), "a real spawn ends the countdown early");
        clock.start(61, 1_200_000_000L);
        check(!clock.visible(), "a late cue must not restart the countdown after a spawn");
        clock.reset();
        clock.start(2, 0);
        clock.tick(50_000_000L);
        clock.tick(100_000_000L);
        check(clock.visible() && clock.remaining() == 0, "an overdue estimate should wait for spawn confirmation");
        check(clock.remainingMillis(100_000_000L) == 0, "millisecond countdown does not go negative");
        for (int i = 3; i <= 42; i++) clock.tick(i * 50_000_000L);
        check(!clock.visible(), "a missing spawn cue must not leave the timer visible indefinitely");
        System.out.println("Relic spawn timing checks passed.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
