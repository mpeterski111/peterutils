package com.peter.peterutils.general.commandkeybind;

import com.carnage.modernui.input.Keybinds;
import com.carnage.modernui.input.KeyNames;

public final class MacroBinding {
    private MacroBinding() { }

    public static int mouse(int button) { return button >= 0 && button < 32 ? Keybinds.mouse(button) : -1; }
    public static boolean isMouse(int code) { return code <= -100 && code >= -131; }
    public static boolean isBound(int code) { return code > 0 || isMouse(code); }

    public static String label(int code, KeyNames names) {
        return isBound(code) ? Keybinds.display(code, names) : "Unbound";
    }
}
