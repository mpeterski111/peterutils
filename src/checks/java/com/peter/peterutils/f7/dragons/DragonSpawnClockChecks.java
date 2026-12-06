package com.peter.peterutils.f7.dragons;

import static com.peter.peterutils.f7.dragons.DragonSpawnClock.Dragon.*;

public final class DragonSpawnClockChecks {
    public static void main(String[] args) {
        check(fromCue(27, 59) == RED && fromCue(85, 56) == ORANGE && fromCue(26, 94) == GREEN
            && fromCue(84, 94) == BLUE && fromCue(56, 125) == PURPLE, "all five warning positions");
        check(fromCue(27.5, 59) == null && fromCue(56, 80) == null, "reject unrelated particles");
        var clock = new DragonSpawnClock();
        clock.cue(RED);
        for (int i = 0; i < 20; i++) clock.tick();
        clock.cue(RED);
        clock.cue(BLUE);
        check(clock.remaining(RED) == 80 && clock.remaining(BLUE) == 100, "independent fixed countdowns; duplicate cues do not restart");
        check(clock.nextDragon() == RED, "earliest spawning dragon is selected");
        clock.spawned(RED);
        check(clock.nextDragon() == null, "priority clears on spawn as in Noamm");
        clock.cue(BLUE);
        check(clock.nextDragon() == BLUE, "next particle selects the remaining dragon");
        for (int i = 0; i < 100; i++) clock.tick();
        check(clock.nextDragon() == null, "HUD hides at zero");
        clock.cue(BLUE);
        check(clock.remaining(BLUE) == 0, "zero countdown stays spawning during grace period");
        for (int i = 0; i < 20; i++) clock.tick();
        clock.cue(BLUE);
        check(clock.remaining(BLUE) == 100, "expired spawn can start a new wave");
        clock.reset();
        check(clock.nextDragon() == null && clock.remaining(BLUE) == 0, "world reset clears countdowns");
        clock.cue(GREEN);
        clock.spawned(7.5, 94);
        check(clock.remaining(GREEN) == 0, "Noamm's actual green box extends farther west than the old approximation");
        clock.cue(ORANGE);
        clock.spawned(101, 56);
        check(clock.remaining(ORANGE) == 0, "Noamm's orange box handles spawns at its eastern edge");
        clock.cue(RED);
        clock.spawned(41, 59);
        check(clock.remaining(RED) == 100, "spawn outside Noamm's red box cannot cancel its countdown");
        clock.cueAt(56, 80);
        check(clock.nextDragon() == RED, "existing countdown remains the priority for an unrelated valid flame burst");
        check(DragonTimerStyle.MILLISECONDS.format(100, true).equals("5000ms"), "Noamm milliseconds default");
        check(DragonTimerStyle.SECONDS.format(99, true).equals("4.9s"), "Noamm float seconds use one decimal");
        check(DragonTimerStyle.TICKS.format(99, true).equals("99t"), "Noamm tick style");
        check(DragonTimerStyle.MILLISECONDS.format(80, false).equals("4000"), "Noamm timer symbol toggle");
        var arena = new DragonArena();
        check(!arena.inPhase(56, 14, 80), "no timers in an unidentified world");
        arena.observeLocation("The Catacombs (M7) Queue");
        check(!arena.inPhase(56, 14, 80), "queue scoreboard is not a dungeon");
        arena.observeLocation("§7The Catacombs §c(M7)");
        check(arena.inPhase(56, 14, 80) && arena.inPhase(56, 45, 80), "Noamm phase-five bounds include Y=45");
        check(!arena.inPhase(56, 46, 80) && !arena.inPhase(150, 14, 80), "outside phase-five boss bounds");
        check(arena.inArena(56, 80), "health tracking retains the dragon arena independently of player flight height");
        arena.reset();
        check(!arena.inPhase(56, 14, 80), "world change clears floor identification");
        check(!arena.inArena(56, 80), "health arena detection also resets on world changes");
        checkServerClock();
        System.out.println("Dragon spawn timing checks passed.");
    }

    private static void checkServerClock() {
        var clock = new DragonServerClock();
        long now = 1_000_000_000L;
        for (int i = 0; i < 19; i++) {
            check(clock.packet(now, null) == 0, "wait for twenty pingless bursts");
            now += 50_000_000L;
        }
        check(clock.packet(now, 1000L) == 1, "fallback starts on twentieth burst");
        check(clock.packet(now + 10_000_000L, null) == 0, "same burst does not tick twice");
        now += 50_000_000L;
        check(clock.packet(now, null) == 1, "normal fallback tick");
        now += 50_000_000L;
        check(clock.packet(now, 1004L) == 3, "time packet fills missing ticks");
        now += 50_000_000L;
        check(clock.packet(now, 1004L) == 1, "detect overcount");
        now += 50_000_000L;
        check(clock.packet(now, null) == 0, "skip an overcounted tick");
        check(clock.ping() == 1, "ping resumes authoritative ticks");
        check(clock.packet(now + 5_000_000_000L, 1100L) == 0, "world with pings never advances from packet bursts");
        clock.resetWorld();
        now += 10_000_000_000L;
        for (int i = 0; i < 20; i++) {
            int ticks = clock.packet(now, null);
            check(ticks == (i == 19 ? 1 : 0), "world reset re-enables fallback detection");
            now += 50_000_000L;
        }
        check(clock.packet(now + 3_000_000_000L, null) == 1, "long freeze does not invent sixty ticks");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
