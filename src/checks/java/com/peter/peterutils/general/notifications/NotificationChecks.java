package com.peter.peterutils.general.notifications;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.instruction.InvokeInstruction;

public final class NotificationChecks {
    public static void main(String[] args) throws IOException {
        long[] time = {0};
        var queue = new NotificationQueue(() -> time[0]);
        queue.toggle("Autoclicker", true);
        time[0] += 1_000_000_000L;
        queue.toggle("Autoclicker", false);
        check(queue.visible().size() == 1 && !queue.visible().getFirst().enabled(), "rapid toggles show only the latest state");
        time[0] += 1_999_999_999L;
        check(queue.visible().size() == 1, "replacement restarts the two-second duration");
        time[0]++;
        check(queue.visible().isEmpty(), "notifications expire exactly at two seconds");
        for (String module : new String[]{"A", "B", "C", "D"}) queue.toggle(module, true);
        check(queue.visible().size() == 3 && queue.visible().getFirst().module().equals("B"), "oldest notifications are bounded");
        queue.clear();
        check(queue.visible().isEmpty(), "disconnect/reset clears old notices");
        time[0] = Long.MAX_VALUE - 1_000_000_000L;
        queue.toggle("A", true);
        time[0] += NotificationQueue.DURATION;
        check(queue.visible().isEmpty(), "elapsed-time expiry survives nanoTime wraparound");
        verifyToggle("general/autoclicker/AutoclickerClient", "handleToggleKey");
        verifyToggle("dungeons/m4macro/M4MacroClient", "lambda$onInitializeClient$");
        verifyToggle("general/hidetooltip/HideTooltipMod", "lambda$onInitializeClient$");
        System.out.println("Toggle notification expiry, replacement, bounds and chat-free keybind checks passed.");
    }

    private static void verifyToggle(String type, String methodPrefix) throws IOException {
        try (var input = NotificationChecks.class.getResourceAsStream("/com/peter/peterutils/" + type + ".class")) {
            check(input != null, "keybind class exists");
            var methods = ClassFile.of().parse(input.readAllBytes()).methods().stream()
                .filter(method -> method.methodName().stringValue().startsWith(methodPrefix)).toList();
            check(!methods.isEmpty(), "keybind callback exists");
            var calls = methods.stream().flatMap(method -> method.code().stream()).flatMap(code -> code.elementStream())
                .filter(element -> element instanceof InvokeInstruction).map(element -> (InvokeInstruction) element).toList();
            check(calls.stream().noneMatch(call -> call.name().equalsString("sendSystemMessage")), "keybind toggles do not write chat: " + type);
            check(calls.stream().anyMatch(call -> call.owner().asInternalName().equals(
                "com/peter/peterutils/general/notifications/ToggleNotifications") && call.name().equalsString("toggle")),
                "keybind toggles use the shared notification queue: " + type);
        }
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
