package com.peter.peterutils.dungeons.invincibility;

import java.util.HashSet;
import java.util.Set;

/** Counts the current chain of unavailable masks/pets, rather than lifetime procs. */
public final class InvincibilityProcSequence {
    private final Set<String> used = new HashSet<>();

    public int proc(String source) {
        // A repeated source means a new activation cycle, even if local tick
        // estimates have not quite reached the server's cooldown expiry yet.
        if (used.contains(source)) reset();
        used.add(source);
        return Math.min(used.size(), 3);
    }

    public void ready(String source) {
        if (used.contains(source)) reset();
    }

    public void reset() { used.clear(); }
}
