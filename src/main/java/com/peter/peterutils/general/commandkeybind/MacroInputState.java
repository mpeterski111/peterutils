package com.peter.peterutils.general.commandkeybind;

import com.peter.peterutils.general.input.ToggleKey;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Shared press state for mouse events and tick polling, so a click fires only once. */
final class MacroInputState {
    private final Map<CommandKeybindConfig.Macro, ToggleKey> keys = new IdentityHashMap<>();

    boolean update(CommandKeybindConfig.Macro macro, boolean down, boolean allowed) {
        return keys.computeIfAbsent(macro, ignored -> new ToggleKey()).update(down, allowed);
    }

    void retain(List<CommandKeybindConfig.Macro> macros) { keys.keySet().retainAll(macros); }
    void clear() { keys.clear(); }
}
