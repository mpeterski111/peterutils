package com.peter.peterutils.dungeons.m4macro;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.charset.StandardCharsets;

public final class M4MacroChecks {
    public static void main(String[] args) throws IOException {
        checkCall("mixin/f7/autoss/MixinClientPacketListener", "onGameMessage",
            "com/peter/peterutils/dungeons/m4macro/M4MacroClient", "onChat");
        checkCall("dungeons/m4macro/M4MacroClient", "onChat",
            "com/peter/peterutils/dungeons/DungeonEntryMessages", "matches");
        checkCall("dungeons/m4macro/M4MacroClient", "onChat",
            "com/peter/peterutils/dungeons/m4macro/M4MacroClient", "disableFromDungeon");
        try (var stream = M4MacroChecks.class.getResourceAsStream("/peterutils.mixins.json")) {
            if (stream == null) throw new AssertionError("Missing mixin configuration");
            String config = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            if (config.contains("dungeons.m4macro.ChatHudMixin")) throw new AssertionError("Obsolete optional chat hook is still registered");
        }
        System.out.println("M4 dungeon-entry auto-disable is wired to the live server-message hook.");
    }

    private static void checkCall(String type, String method, String owner, String name) throws IOException {
        try (var stream = M4MacroChecks.class.getResourceAsStream("/com/peter/peterutils/" + type + ".class")) {
            if (stream == null) throw new AssertionError("Missing class " + type);
            boolean found = ClassFile.of().parse(stream.readAllBytes()).methods().stream()
                .filter(value -> value.methodName().equalsString(method)).flatMap(value -> value.code().stream())
                .flatMap(code -> code.elementStream()).anyMatch(element -> element instanceof InvokeInstruction call
                    && call.owner().asInternalName().equals(owner) && call.name().equalsString(name));
            if (!found) throw new AssertionError("Missing M4 auto-disable call: " + type + "." + method + " -> " + owner + "." + name);
        }
    }
}
