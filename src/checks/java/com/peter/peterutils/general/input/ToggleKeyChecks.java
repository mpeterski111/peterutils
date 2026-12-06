package com.peter.peterutils.general.input;

public final class ToggleKeyChecks {
    public static void main(String[] args) {
        ToggleKey key = new ToggleKey();
        check(!key.update(false, true), "idle does not toggle");
        check(!key.update(true, false), "typing the bound key in chat does not toggle");
        check(!key.update(true, true), "closing chat with the key held does not toggle");
        check(!key.update(false, true), "release does not toggle");
        check(key.update(true, true), "a new gameplay press toggles");
        check(!key.update(true, true), "holding does not repeat");
        check(!key.update(false, false), "release is tracked while a screen is open");
        check(!key.update(true, false), "rebinding or typing does not toggle");
        check(!key.update(true, true), "returning to gameplay still requires a new press");
        key.update(false, true);
        check(key.update(true, true), "the next physical press works");
        System.out.println("Toggle keys ignore held input when chat or settings close.");
    }

    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
