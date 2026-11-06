package com.peter.peterutils.general.autoclicker;

import java.util.ArrayDeque;

/** Rolling one-second count of Minecraft attack attempts, regardless of input source. */
public final class CpsCounter {
    private static final ArrayDeque<Long> clicks = new ArrayDeque<>();
    public static void recordAttack() {
        long now = System.nanoTime();
        prune(now);
        clicks.addLast(now);
    }
    public static int current() { prune(System.nanoTime()); return clicks.size(); }
    private static void prune(long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() >= 1_000_000_000L) clicks.removeFirst();
    }
}
