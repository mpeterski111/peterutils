package com.peter.peterutils.f7.dragons;

import static com.peter.peterutils.f7.dragons.DragonSpawnClock.Dragon.*;

public final class DragonSpawnClockChecks {
    public static void main(String[] args) {
        check(fromCue(27, 59) == RED && fromCue(85, 56) == ORANGE && fromCue(26, 94) == GREEN
            && fromCue(84, 94) == BLUE && fromCue(56, 125) == PURPLE, "all five warning positions");
        check(fromCue(27.5, 59) == null && fromCue(56, 80) == null, "reject unrelated flame positions");
        check(fromSpawn(84.5, 56.5) == ORANGE, "map the actual spawn to its countdown");
        var clock = new DragonSpawnClock();
        clock.cue(RED, 100, 0);
        for (int i = 1; i <= 20; i++) clock.tick(i * 50_000_000L);
        clock.cue(RED, 100, 1_010_000_000L);
        clock.cue(BLUE, 100, 1_010_000_000L);
        check(clock.remainingMillis(RED, 1_025_000_000L) == 3975, "existing timer interpolates from the last server tick");
        check(clock.remainingMillis(BLUE, 1_025_000_000L) == 4985, "new timer interpolates from its own warning");
        check(clock.remainingMillis(BLUE, 1_200_000_000L) == 4951, "millisecond display waits for the server during lag");
        check(clock.remaining(RED) == 80 && clock.remaining(BLUE) == 100, "overlapping warnings stay independent");
        check(clock.nextDragon() == RED, "show the nearest spawn when multiple dragons are pending");
        check(clock.spawned(RED) == 20, "spawn measures from the first warning");
        clock.cue(RED, 100, 1_025_000_000L);
        check(clock.remaining(RED) == 0 && clock.remaining(BLUE) == 100, "entity spawn stops only its own timer");
        check(clock.nextDragon() == BLUE, "show the next countdown when the first dragon spawns");
        clock.cue(ORANGE, 100, 1_025_000_000L);
        check(clock.remaining(ORANGE) == 100, "the next dragon can start immediately");
        for (int i = 21; i <= 120; i++) clock.tick(i * 50_000_000L);
        check(clock.remaining(BLUE) == 0 && clock.remaining(ORANGE) == 0, "missed entities expire by server ticks");
        clock.cue(RED, 100, 6_000_000_000L);
        check(clock.remaining(RED) == 100, "a later wave can reuse the same dragon");
        clock.reset();
        check(clock.remaining(RED) == 0, "world changes clear old timers");
        clock.cue(PURPLE, 100, 0);
        for (int i = 1; i <= 110; i++) clock.tick(i * 50_000_000L);
        check(clock.awaitingSpawn(PURPLE), "a late dragon remains pending for a short grace period");
        check(clock.nextDragon() == PURPLE, "keep the pending dragon visible during the grace period");
        clock.cue(PURPLE, 100, 5_500_000_000L);
        check(clock.spawned(PURPLE) == 110, "a late warning does not restart the same countdown");
        check(clock.stableDuration(PURPLE, 110) == -1, "one observation must not change the default");
        clock.reset();
        check(clock.stableDuration(RED, 109) == -1, "observations are independent by color");
        check(clock.stableDuration(PURPLE, 109) == 110, "repeated late spawns can calibrate across runs");
        check(clock.stableDuration(PURPLE, 150) == -1, "ignore implausible spawn timings");
        clock.cue(GREEN, 100, 0);
        for (int i = 1; i <= 120; i++) clock.tick(i * 50_000_000L);
        check(clock.nextDragon() == null, "expired warnings leave the single timer empty");
        System.out.println("Dragon spawn timing checks passed.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
