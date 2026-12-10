package com.peter.peterutils.general.chatalerts;

import java.util.function.LongSupplier;
import java.util.regex.Pattern;

/** Exact visible-text matching and a single replaceable title, timed independently of ticks. */
final class ChatAlertState {
    private static final Pattern FORMATTING = Pattern.compile("§.");
    private final LongSupplier clock;
    private String title;
    private long until;
    private boolean preview;

    ChatAlertState(LongSupplier clock) { this.clock = clock; }

    static String plain(String value) {
        return value == null ? "" : FORMATTING.matcher(value).replaceAll("").strip();
    }

    static boolean matches(String trigger, String message) {
        String expected = plain(trigger);
        return !expected.isBlank() && expected.equals(plain(message));
    }

    boolean receive(boolean enabled, String trigger, String titleText, String message, double seconds) {
        if (!enabled || !matches(trigger, message)) return false;
        show(plain(titleText).isBlank() ? plain(message) : plain(titleText), seconds, false);
        return true;
    }

    void preview(String titleText, String trigger, double seconds) {
        String text = plain(titleText);
        if (text.isBlank()) text = plain(trigger);
        show(text.isBlank() ? "Custom alert" : text, seconds, true);
    }

    private void show(String text, double seconds, boolean preview) {
        double duration = Double.isFinite(seconds) ? Math.clamp(seconds, 0.5, 30) : 2;
        title = text;
        until = clock.getAsLong() + Math.round(duration * 1_000_000_000);
        this.preview = preview;
    }

    String text() {
        if (title != null && clock.getAsLong() - until >= 0) clear();
        return title;
    }

    boolean isPreview() { return preview; }

    void clear() {
        title = null;
        until = 0;
        preview = false;
    }
}
