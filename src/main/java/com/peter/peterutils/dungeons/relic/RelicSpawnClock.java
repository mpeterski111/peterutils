package com.peter.peterutils.dungeons.relic;

final class RelicSpawnClock {
    private static final int SPAWN_GRACE_TICKS = 40;
    private int remaining;
    private boolean started;
    private boolean confirmed;

    void start(int delayTicks) {
        if (started || confirmed) return;
        remaining = delayTicks;
        started = true;
    }

    void spawned() { confirmed = true; }

    int remaining() { return remaining; }

    boolean visible() { return started && !confirmed && remaining > -SPAWN_GRACE_TICKS; }

    void tick() {
        if (visible()) remaining--;
    }

    void reset() {
        remaining = 0;
        started = confirmed = false;
    }
}
