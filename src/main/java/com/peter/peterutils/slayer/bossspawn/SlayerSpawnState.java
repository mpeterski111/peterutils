package com.peter.peterutils.slayer.bossspawn;

import java.util.function.LongSupplier;
import java.util.regex.Pattern;

/** Only the personal quest notification can trigger an alert, never nearby entities. */
final class SlayerSpawnState {
    enum Kind {
        BOSS("boss spawned"), MINIBOSS("miniboss spawned");
        final String title;
        Kind(String title) { this.title = title; }
    }
    private static final Pattern FORMATTING = Pattern.compile("§.");
    private static final String NAME = "[\\p{L}\\p{N}][\\p{L}\\p{N} '\\-]{0,79}";
    private static final Pattern SPAWN = Pattern.compile(
        "SLAYER BOSS! The (?:☠\\uFE0F?\\s*)?" + NAME + " spawned!");
    private static final Pattern MINI_SPAWN = Pattern.compile("MINIBOSS! (?:A|An) " + NAME + " spawned!");
    private final LongSupplier clock;
    private final Kind kind;
    private boolean active, preview, received;
    private long shownAt, durationNanos, lastReceived;
    private String lastMessage;

    SlayerSpawnState(Kind kind, LongSupplier clock) { this.kind = kind; this.clock = clock; }

    static String plain(String message) {
        return message == null ? "" : FORMATTING.matcher(message).replaceAll("").replace('\u00A0', ' ').strip();
    }

    static boolean matches(Kind kind, String message) {
        return (kind == Kind.BOSS ? SPAWN : MINI_SPAWN).matcher(plain(message)).matches();
    }

    boolean receive(String message, double seconds) {
        String text = plain(message);
        if (!matches(kind, text)) return false;
        long now = clock.getAsLong();
        if (received && text.equals(lastMessage) && now - lastReceived < 500_000_000L) return false;
        received = true;
        lastReceived = now;
        lastMessage = text;
        show(seconds, false);
        return true;
    }

    void preview(double seconds) { show(seconds, true); }

    private void show(double seconds, boolean preview) {
        double duration = Double.isFinite(seconds) ? Math.clamp(seconds, 0.5, 10) : 2;
        shownAt = clock.getAsLong();
        durationNanos = Math.round(duration * 1_000_000_000L);
        active = true;
        this.preview = preview;
    }

    boolean visible() {
        if (active && clock.getAsLong() - shownAt >= durationNanos) { active = false; preview = false; }
        return active;
    }

    boolean isPreview() { return preview; }

    void dismiss() { active = preview = false; }

    void clear() {
        active = preview = received = false;
        lastMessage = null;
        shownAt = durationNanos = lastReceived = 0;
    }
}
