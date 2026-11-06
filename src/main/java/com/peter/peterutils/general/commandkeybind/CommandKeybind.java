package com.peter.peterutils.general.commandkeybind;

import com.peter.peterutils.MinecraftGuiAccess;
import com.mojang.blaze3d.platform.InputConstants;
import com.peter.peterutils.MinecraftVersionCompat;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

public final class CommandKeybind {
    private static final Set<CommandKeybindConfig.Macro> KEYS_DOWN =
        Collections.newSetFromMap(new IdentityHashMap<>());

    private CommandKeybind() { }

    public static void register() {
        CommandKeybindConfig.get();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            CommandKeybindConfig config = CommandKeybindConfig.get();
            KEYS_DOWN.retainAll(config.macros);
            for (CommandKeybindConfig.Macro macro : config.macros) {
                boolean down = MinecraftVersionCompat.isKeyDown(client, macro.keyCode);
                boolean wasDown = KEYS_DOWN.contains(macro);
                if (down) KEYS_DOWN.add(macro); else KEYS_DOWN.remove(macro);
                if (down && !wasDown && config.enabled && MinecraftGuiAccess.screen(client) == null
                    && client.getConnection() != null) {
                    String command = macro.command.trim();
                    while (command.startsWith("/")) command = command.substring(1).trim();
                    if (!command.isEmpty()) client.getConnection().sendCommand(command);
                }
            }
        });
    }
}
