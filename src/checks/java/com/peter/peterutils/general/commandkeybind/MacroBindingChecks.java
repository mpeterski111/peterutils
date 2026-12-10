package com.peter.peterutils.general.commandkeybind;

import com.google.gson.Gson;
import java.lang.classfile.ClassFile;
import java.util.List;

public final class MacroBindingChecks {
    public static void main(String[] args) throws Exception {
        String[] labels = {"Mouse L", "Mouse R", "Mouse M", "Mouse 4", "Mouse 5", "Mouse 6", "Mouse 7", "Mouse 8"};
        for (int button = 0; button < labels.length; button++) {
            int encoded = MacroBinding.mouse(button);
            check(encoded == -100 - button && MacroBinding.isBound(encoded) && MacroBinding.isMouse(encoded), "mouse button encoding survives config storage");
            check(MacroBinding.label(encoded, code -> "keyboard").equals(labels[button]), "mouse label is not Unbound");
        }
        check(MacroBinding.label(-1, null).equals("Unbound") && MacroBinding.label(0, null).equals("Unbound"), "unbound sentinel is separate from mouse buttons");
        check(MacroBinding.label(81, code -> "Q").equals("Q"), "keyboard binding labels still work");
        check(!MacroBinding.isBound(-2) && MacroBinding.mouse(-1) == -1 && MacroBinding.mouse(32) == -1, "invalid mouse codes cannot become bindings");
        var first = new CommandKeybindConfig.Macro("/warp home", MacroBinding.mouse(4));
        var second = new CommandKeybindConfig.Macro("/warp home", MacroBinding.mouse(4));
        var reloaded = new Gson().fromJson(new Gson().toJson(first), CommandKeybindConfig.Macro.class);
        check(reloaded.keyCode == -104 && reloaded.command.equals(first.command), "saved side-button bindings round-trip without changing their command");

        var input = new MacroInputState();
        check(input.update(first, true, true), "physical mouse press fires");
        check(!input.update(first, true, true), "tick polling after the mouse event does not double-fire");
        check(input.update(second, true, true), "separate macros keep independent press state");
        check(!input.update(first, false, true) && input.update(first, true, true), "a short release/press between ticks still fires the next click");
        for (int tick = 0; tick < 20; tick++) check(!input.update(first, true, true), "holding does not spam commands");
        input.update(first, false, false);
        check(!input.update(first, true, false), "clicks in chat, settings and disabled state cannot fire");
        check(!input.update(first, true, true), "closing a menu with the button held cannot fire");
        input.update(first, false, true);
        check(input.update(first, true, true), "release rearms the gameplay binding");
        input.update(first, true, false);
        check(!input.update(first, true, true), "snapshotting held inputs on focus/menu transitions suppresses a stale press");
        input.clear();
        check(input.update(first, true, true), "disconnect clears old press state");
        input.retain(List.of());
        check(input.update(first, true, true), "deleted macro state is discarded");

        for (String name : List.of("MultiChatMacrosScreen", "ChatMacrosScreen")) {
            try (var stream = MacroBindingChecks.class.getResourceAsStream("/com/peter/peterutils/" + name + ".class")) {
                var model = ClassFile.of().parse(stream.readAllBytes());
                check(model.methods().stream().anyMatch(method -> method.methodName().equalsString("mouseClicked")
                    && method.methodType().equalsString("(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z")),
                    name + " captures mouse clicks before the shared right-click copy handler");
            }
        }
        System.out.println("Macro mouse capture, labels, persistence, short clicks, press deduplication and menu guards passed.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
