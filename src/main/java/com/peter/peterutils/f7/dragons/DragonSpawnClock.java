package com.peter.peterutils.f7.dragons;

import java.util.EnumMap;

/** Tracks independent warning bursts for the five M7 dragon statues. */
final class DragonSpawnClock {
    private static final int QUIET_TICKS = 20;
    private static final int MIN_SAMPLE_TICKS = 70;
    private static final int MAX_SAMPLE_TICKS = 130;
    private static final int SAMPLE_TOLERANCE_TICKS = 2;
    private static final int SPAWN_GRACE_TICKS = 20;

    enum Dragon {
        RED("Red", 0xFFFF5555, 24, 30, 56, 62),
        ORANGE("Orange", 0xFFFFAA00, 82, 88, 53, 59),
        GREEN("Green", 0xFF55FF55, 23, 29, 91, 97),
        BLUE("Blue", 0xFF55FFFF, 82, 88, 91, 97),
        PURPLE("Purple", 0xFFFF55FF, 53, 59, 122, 128);

        final String label;
        final int color;
        final int minX, maxX, minZ, maxZ;

        Dragon(String label, int color, int minX, int maxX, int minZ, int maxZ) {
            this.label = label;
            this.color = color;
            this.minX = minX;
            this.maxX = maxX;
            this.minZ = minZ;
            this.maxZ = maxZ;
        }

        static Dragon fromCue(double x, double z) {
            if (x % 1 != 0 || z % 1 != 0) return null;
            for (Dragon dragon : values()) {
                if (x >= dragon.minX && x <= dragon.maxX && z >= dragon.minZ && z <= dragon.maxZ) return dragon;
            }
            return null;
        }

        static Dragon fromSpawn(double x, double z) {
            for (Dragon dragon : values()) {
                if (x >= dragon.minX - 14 && x <= dragon.maxX + 14
                    && z >= dragon.minZ - 14 && z <= dragon.maxZ + 14) return dragon;
            }
            return null;
        }
    }

    private record Warning(long startedAt, long startedAtNanos, int duration) { }

    private final EnumMap<Dragon, Warning> warnings = new EnumMap<>(Dragon.class);
    private final EnumMap<Dragon, Long> lastCues = new EnumMap<>(Dragon.class);
    private final EnumMap<Dragon, Integer> lastObservations = new EnumMap<>(Dragon.class);
    private long tick;
    private long lastTickNanos;

    void cue(Dragon dragon, int delayTicks, long nowNanos) {
        Long previousCue = lastCues.put(dragon, tick);
        if (remaining(dragon) == 0 && !awaitingSpawn(dragon)
            && (previousCue == null || tick - previousCue > QUIET_TICKS)) {
            warnings.put(dragon, new Warning(tick, nowNanos, delayTicks));
        }
    }

    int spawned(Dragon dragon) {
        Warning warning = warnings.remove(dragon);
        lastCues.put(dragon, tick);
        return warning == null ? -1 : (int) (tick - warning.startedAt());
    }

    int stableDuration(Dragon dragon, int observedTicks) {
        if (observedTicks < MIN_SAMPLE_TICKS || observedTicks > MAX_SAMPLE_TICKS) return -1;
        Integer previous = lastObservations.put(dragon, observedTicks);
        if (previous == null || Math.abs(previous - observedTicks) > SAMPLE_TOLERANCE_TICKS) return -1;
        return (previous + observedTicks + 1) / 2;
    }

    int remaining(Dragon dragon) {
        Warning warning = warnings.get(dragon);
        if (warning == null) return 0;
        return (int) Math.max(0, warning.startedAt() + warning.duration() - tick);
    }

    Dragon nextDragon() {
        Dragon next = null;
        long earliestDeadline = Long.MAX_VALUE;
        for (var entry : warnings.entrySet()) {
            Warning warning = entry.getValue();
            long deadline = warning.startedAt() + warning.duration();
            if (tick - deadline >= SPAWN_GRACE_TICKS || deadline >= earliestDeadline) continue;
            next = entry.getKey();
            earliestDeadline = deadline;
        }
        return next;
    }

    int remainingMillis(Dragon dragon, long nowNanos) {
        int remainingTicks = remaining(dragon);
        if (remainingTicks == 0) return 0;
        Warning warning = warnings.get(dragon);
        long startNanos = tick == warning.startedAt() ? warning.startedAtNanos() : lastTickNanos;
        int elapsedMillis = (int) Math.clamp((nowNanos - startNanos) / 1_000_000L, 0L, 49L);
        return remainingTicks * 50 - elapsedMillis;
    }

    boolean awaitingSpawn(Dragon dragon) {
        Warning warning = warnings.get(dragon);
        if (warning == null) return false;
        long overdue = tick - warning.startedAt() - warning.duration();
        return overdue >= 0 && overdue < SPAWN_GRACE_TICKS;
    }

    void tick(long nowNanos) {
        tick++;
        lastTickNanos = nowNanos;
    }

    void reset() {
        tick = 0;
        warnings.clear();
        lastCues.clear();
        // Keep observations across runs so repeated spawns can confirm a correction.
    }
}
