package com.peter.peterutils.dungeons.relic;

final class RelicSpawnClock {
    private static final int SPAWN_GRACE_TICKS = 40;
    private static final int MILLIS_PER_TICK = 50;
    private int remaining;
    private long lastTickNanos;
    private boolean started;
    private boolean confirmed;

    void start(int delayTicks, long nowNanos) {
        if (started || confirmed) return;
        remaining = delayTicks;
        lastTickNanos = nowNanos;
        started = true;
    }

    void spawned() { confirmed = true; }

    int remaining() { return remaining; }

    int remainingMillis(long nowNanos) {
        if (remaining <= 0) return 0;
        // Interpolate within the current server tick and wait for the next one during lag.
        int elapsedMillis = (int) Math.clamp((nowNanos - lastTickNanos) / 1_000_000L, 0L, MILLIS_PER_TICK - 1L);
        return remaining * MILLIS_PER_TICK - elapsedMillis;
    }

    boolean visible() { return started && !confirmed && remaining > -SPAWN_GRACE_TICKS; }

    void tick(long nowNanos) {
        if (visible()) {
            remaining--;
            lastTickNanos = nowNanos;
        }
    }

    void reset() {
        remaining = 0;
        started = confirmed = false;
    }
}
