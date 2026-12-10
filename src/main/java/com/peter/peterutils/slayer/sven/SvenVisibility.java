package com.peter.peterutils.slayer.sven;

final class SvenVisibility {
    private SvenVisibility() { }

    static boolean hide(boolean possessed, int target, int chief) {
        // Keep every wolf visible until the solver can identify the possessed one.
        return !possessed || (target >= 0 && target != chief);
    }
}
