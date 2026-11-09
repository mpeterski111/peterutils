package com.peter.peterutils.dungeons.relic;

public final class RelicSpawnClockChecks {
    public static void main(String[] args) {
        var clock = new RelicSpawnClock();
        clock.start(61);
        for (int i = 0; i < 20; i++) clock.tick();
        clock.start(61);
        check(clock.visible() && clock.remaining() == 41, "repeated death sound must not restart the timer");
        clock.spawned();
        check(!clock.visible(), "a real spawn ends the countdown early");
        clock.start(61);
        check(!clock.visible(), "a late cue must not restart the countdown after a spawn");
        clock.reset();
        clock.start(2);
        clock.tick();
        clock.tick();
        check(clock.visible() && clock.remaining() == 0, "an overdue estimate should wait for spawn confirmation");
        for (int i = 0; i < 40; i++) clock.tick();
        check(!clock.visible(), "a missing spawn cue must not leave the timer visible indefinitely");
        System.out.println("Relic spawn timing checks passed.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
