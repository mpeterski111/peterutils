package com.peter.peterutils.general.chat;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.instruction.InvokeInstruction;

public final class ChatCursorChecks {
    public static void main(String[] args) throws IOException {
        Object chat = new Object();
        Object settings = new Object();
        ChatCursorState.trackInput(chat);
        check(ChatCursorState.isChatInput(chat), "chat input is recognized without querying the current screen");
        check(!ChatCursorState.isChatInput(settings), "settings input keeps its cursor");
        check(ChatCursorState.hideCursor(chat, true, false), "enabled Chat module can hide the cursor");
        check(!ChatCursorState.hideCursor(chat, true, true), "Chat cursor on restores normal cursor rendering");
        check(!ChatCursorState.hideCursor(chat, false, false), "disabled Chat module restores the vanilla cursor");
        check(!ChatCursorState.hideCursor(settings, true, false), "cursor preference never changes settings text fields");
        check(!ChatCursorState.hideCursor(null, true, false), "no cursor suppression without tracked input");
        Object reopened = new Object();
        ChatCursorState.trackInput(reopened);
        check(!ChatCursorState.isChatInput(chat) && ChatCursorState.isChatInput(reopened),
            "reopening chat replaces the tracked input");
        ChatCursorState.trackInput(null);
        check(!ChatCursorState.isChatInput(null) && !ChatCursorState.isChatInput(reopened), "empty references do not match");
        try (var input = ChatCursorChecks.class.getResourceAsStream("/com/peter/peterutils/mixin/general/chatcopy/ChatInputCursorMixin.class")) {
            var model = ClassFile.of().parse(input.readAllBytes());
            long guards = model.methods().stream().flatMap(method -> method.code().stream()).flatMap(code -> code.elementStream())
                .filter(element -> element instanceof InvokeInstruction invoke
                    && invoke.owner().asInternalName().equals("com/peter/peterutils/general/chat/ChatCursorState")
                    && invoke.name().equalsString("hideCursor")).count();
            check(guards == 3, "blink, insertion and append cursor hooks all use the live setting");
        }

        // Validate the actual Minecraft injection point for each supported target.
        // This does not create a window or initialize a Minecraft client.
        try (var input = ChatCursorChecks.class.getResourceAsStream("/net/minecraft/client/gui/components/EditBox.class")) {
            check(input != null, "Minecraft EditBox bytecode is available");
            var model = ClassFile.of().parse(input.readAllBytes());
            long calls = model.methods().stream()
                .filter(method -> method.methodName().equalsString("extractWidgetRenderState"))
                .flatMap(method -> method.code().stream())
                .flatMap(code -> code.elementStream())
                .filter(element -> element instanceof InvokeInstruction invoke
                    && invoke.owner().asInternalName().equals("net/minecraft/client/gui/components/TextCursorUtils")
                    && invoke.name().equalsString("isCursorVisible") && invoke.type().equalsString("(J)Z"))
                .count();
            check(calls == 1, "chat cursor redirect matches exactly one real render call");
            for (String name : new String[]{"extractInsertCursor", "extractAppendCursor"}) {
                long drawCalls = model.methods().stream()
                    .filter(method -> method.methodName().equalsString("extractWidgetRenderState"))
                    .flatMap(method -> method.code().stream()).flatMap(code -> code.elementStream())
                    .filter(element -> element instanceof InvokeInstruction invoke
                        && invoke.owner().asInternalName().equals("net/minecraft/client/gui/components/TextCursorUtils")
                        && invoke.name().equalsString(name)).count();
                check(drawCalls == 1, "direct cursor suppression hook matches " + name);
            }
        }
        try (var input = ChatCursorChecks.class.getResourceAsStream("/net/minecraft/client/gui/screens/ChatScreen.class")) {
            check(input != null, "Minecraft ChatScreen bytecode is available");
            var model = ClassFile.of().parse(input.readAllBytes());
            check(model.fields().stream().anyMatch(field -> field.fieldName().equalsString("input")
                && field.fieldType().equalsString("Lnet/minecraft/client/gui/components/EditBox;")), "chat input field matches the mixin shadow");
            check(model.methods().stream().anyMatch(method -> method.methodName().equalsString("init")
                && method.methodType().equalsString("()V")), "chat init hook exists");
        }
        System.out.println("Chat cursor identity and Minecraft render hook checks passed.");
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
