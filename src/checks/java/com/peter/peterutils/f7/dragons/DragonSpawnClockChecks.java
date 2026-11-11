package com.peter.peterutils.f7.dragons;

import static com.peter.peterutils.f7.dragons.DragonSpawnClock.Dragon.*;

public final class DragonSpawnClockChecks {
    public static void main(String[] args) {
        check(fromCue(27, 59) == RED && fromCue(85, 56) == ORANGE && fromCue(26, 94) == GREEN
            && fromCue(84, 94) == BLUE && fromCue(56, 125) == PURPLE, "all five warning positions");
        check(fromCue(27.5, 59) == null && fromCue(56, 80) == null, "reject unrelated flame positions");
        check(fromSpawn(84.5, 56.5) == ORANGE, "map the actual spawn to its countdown");
        var clock = new DragonSpawnClock();
        clock.cue(RED, 100);
        for (int i = 0; i < 20; i++) clock.tick();
        clock.cue(RED, 100);
        clock.cue(BLUE, 100);
        check(clock.remaining(RED) == 80 && clock.remaining(BLUE) == 100, "overlapping warnings stay independent");
        check(clock.spawned(RED) == 20, "spawn measures from the first warning");
        clock.cue(RED, 100);
        check(clock.remaining(RED) == 0 && clock.remaining(BLUE) == 100, "entity spawn stops only its own timer");
        clock.cue(ORANGE, 100);
        check(clock.remaining(ORANGE) == 100, "the next dragon can start immediately");
        for (int i = 0; i < 100; i++) clock.tick();
        check(clock.remaining(BLUE) == 0 && clock.remaining(ORANGE) == 0, "missed entities expire by server ticks");
        clock.cue(RED, 100);
        check(clock.remaining(RED) == 100, "a later wave can reuse the same dragon");
        clock.reset();
        check(clock.remaining(RED) == 0, "world changes clear old timers");
        clock.cue(PURPLE, 100);
        for (int i = 0; i < 110; i++) clock.tick();
        check(clock.awaitingSpawn(PURPLE), "a late dragon remains pending for a short grace period");
        clock.cue(PURPLE, 100);
        check(clock.spawned(PURPLE) == 110, "a late warning does not restart the same countdown");
        check(clock.stableDuration(PURPLE, 110) == -1, "one observation must not change the default");
        clock.reset();
        check(clock.stableDuration(RED, 109) == -1, "observations are independent by color");
        check(clock.stableDuration(PURPLE, 109) == 110, "repeated late spawns can calibrate across runs");
        check(clock.stableDuration(PURPLE, 150) == -1, "ignore implausible spawn timings");
        System.out.println("Dragon spawn timing checks passed.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
