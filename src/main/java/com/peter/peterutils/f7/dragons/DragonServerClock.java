package com.peter.peterutils.f7.dragons;

/** NoammAddons ServerTickFixer, adapted for the dragon timer's packet observer. */
final class DragonServerClock {
    private static final long BURST_WINDOW = 38_000_000L;
    private long lastBurst;
    private int pinglessBursts;
    private long anchorGameTime = -1;
    private long postedTicks;
    private long pendingSkips;
    private boolean usingPings = true;
    private boolean worldHasPings;

    int ping() {
        pinglessBursts = 0;
        worldHasPings = true;
        anchorGameTime = -1;
        usingPings = true;
        return 1;
    }

    int packet(long now, Long gameTime) {
        if (usingPings) {
            if (worldHasPings || now - lastBurst <= BURST_WINDOW) return 0;
            pinglessBursts = now - lastBurst > 250_000_000L ? 1 : pinglessBursts + 1;
            lastBurst = now;
            if (pinglessBursts < 20) return 0;
            usingPings = false;
            reset();
        }

        long count = 0;
        if (now - lastBurst > BURST_WINDOW) {
            long gap = now - lastBurst;
            long ticks = lastBurst == 0 || gap > 2_000_000_000L
                ? 1 : Math.max(1, (long) (gap / 50_000_000.0 + 0.4));
            lastBurst = now;
            long skipped = Math.min(ticks, pendingSkips);
            pendingSkips -= skipped;
            count = ticks - skipped;
            if (anchorGameTime != -1) postedTicks += count;
        }

        if (gameTime != null) {
            if (anchorGameTime == -1) {
                anchorGameTime = gameTime;
                postedTicks = 0;
                pendingSkips = 0;
            } else {
                long deficit = gameTime - anchorGameTime - postedTicks;
                if (deficit < -100 || deficit > 100) reset();
                else {
                    pendingSkips = Math.max(0, -deficit);
                    if (deficit > 0) {
                        count += deficit;
                        postedTicks += deficit;
                    }
                }
            }
        }
        return (int) count;
    }

    void resetWorld() {
        worldHasPings = false;
        usingPings = true;
        pinglessBursts = 0;
        reset();
    }

    private void reset() {
        lastBurst = 0;
        anchorGameTime = -1;
        postedTicks = 0;
        pendingSkips = 0;
    }
}
