package com.peter.peterutils.general.input;

/** Track physical presses even while a screen prevents the binding from firing. */
public final class ToggleKey {
    private boolean held;

    public boolean update(boolean down, boolean allowed) {
        boolean pressed = down && !held;
        held = down;
        return pressed && allowed;
    }
}
