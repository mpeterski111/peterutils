package com.peter.peterutils.general.ragtimer;

import java.util.function.LongSupplier;

/** A local attempt can arm detection; only a server cast cue starts the buff. */
final class RagTimerState {
    enum Phase { IDLE, ARMED, CHANNEL, BUFF }
    private static final long SECOND = 1_000_000_000L;
    private final LongSupplier clock;
    private Phase phase = Phase.IDLE;
    private long attemptedAt, channelAt, buffAt;
    private boolean preview;

    RagTimerState(LongSupplier clock) { this.clock = clock; }

    boolean arm() {
        tick();
        if (preview) clear();
        if (phase != Phase.IDLE) return false;
        phase = Phase.ARMED;
        attemptedAt = clock.getAsLong();
        return true;
    }

    void acknowledge() {
        tick();
        if (phase != Phase.ARMED || clock.getAsLong() - attemptedAt > 2 * SECOND) return;
        phase = Phase.CHANNEL;
        channelAt = clock.getAsLong();
    }

    boolean confirm() {
        tick();
        long age = clock.getAsLong() - attemptedAt;
        if (!pending() || age < 2 * SECOND || age > 6 * SECOND) return false;
        phase = Phase.BUFF;
        buffAt = clock.getAsLong();
        return true;
    }

    void cancel() { if (pending()) clear(); }

    void swapped() {
        // A swap near the end can precede receipt of the successful cast packet.
        if (pending() && clock.getAsLong() - attemptedAt < 2_750_000_000L) clear();
    }

    void tick() {
        long now = clock.getAsLong();
        if (phase == Phase.BUFF && now - buffAt >= 10 * SECOND) clear();
        else if (pending() && now - attemptedAt > 6 * SECOND) clear();
    }

    boolean pending() { return phase == Phase.ARMED || phase == Phase.CHANNEL; }
    boolean isPreview() { return preview; }
    boolean buff() { tick(); return phase == Phase.BUFF; }

    String text(boolean label, boolean showChannel) {
        return text(label, showChannel, false);
    }

    String text(boolean label, boolean showChannel, boolean milliseconds) {
        tick();
        long left;
        String prefix;
        if (phase == Phase.BUFF) { left = 10 * SECOND - (clock.getAsLong() - buffAt); prefix = "Rag: "; }
        else if (phase == Phase.CHANNEL && showChannel) { left = 3 * SECOND - (clock.getAsLong() - channelAt); prefix = "Rag channel: "; }
        else return null;
        if (left <= 0) return null;
        if (milliseconds) return (label ? prefix : "") + (left + 999_999L) / 1_000_000L + "ms";
        long tenths = (left + 99_999_999L) / 100_000_000L;
        return (label ? prefix : "") + tenths / 10 + "." + tenths % 10 + "s";
    }

    void preview() {
        clear();
        phase = Phase.BUFF;
        buffAt = clock.getAsLong();
        preview = true;
    }

    void clear() { phase = Phase.IDLE; preview = false; attemptedAt = channelAt = buffAt = 0; }
}
