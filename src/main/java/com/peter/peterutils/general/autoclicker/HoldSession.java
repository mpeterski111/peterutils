package com.peter.peterutils.general.autoclicker;

/** Tracks release-to-rearm behavior across menus, focus changes and item swaps. */
public final class HoldSession {
    private boolean leftBlocked;
    private boolean rightBlocked;
    private boolean screenOpen;
    private boolean focused = true;
    private int slot = -1;

    public void update(boolean left, boolean right, boolean screen, boolean focus, int currentSlot, boolean stopOnSwap) {
        if (!focus) {
            leftBlocked = rightBlocked = true;
            screenOpen = screen;
            focused = false;
            slot = currentSlot;
            return;
        }
        if (!left) leftBlocked = false;
        if (!right) rightBlocked = false;
        if ((screenOpen && !screen) || (focused && !focus)
            || (stopOnSwap && slot != -1 && currentSlot != slot)) {
            leftBlocked = left;
            rightBlocked = right;
        }
        screenOpen = screen;
        focused = focus;
        slot = currentSlot;
    }

    public boolean allowed(boolean left) { return !(left ? leftBlocked : rightBlocked); }

    public boolean changedSlot(int current) { return slot != -1 && current != slot; }

    public void blockUntilRelease(boolean left, boolean right) {
        leftBlocked = left;
        rightBlocked = right;
        screenOpen = false;
    }

    public void reset() {
        leftBlocked = rightBlocked = screenOpen = false;
        focused = true;
        slot = -1;
    }
}
