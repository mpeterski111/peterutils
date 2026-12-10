package com.peter.peterutils.general.commandkeybind;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.MinecraftVersionCompat;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;

public final class CommandKeybind {
    private static final MacroInputState INPUT = new MacroInputState();
    private static boolean focused;

    private CommandKeybind() { }

    public static void register() {
        CommandKeybindConfig.get();
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) ->
            ScreenEvents.remove(screen).register(closed -> suppressHeldInputs(client)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { INPUT.clear(); focused = false; });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            CommandKeybindConfig config = CommandKeybindConfig.get();
            INPUT.retain(config.macros);
            if (client.isWindowActive() && !focused) suppressHeldInputs(client);
            focused = client.isWindowActive();
            for (CommandKeybindConfig.Macro macro : config.macros) {
                if (INPUT.update(macro, down(client, macro.keyCode), allowed(client))) run(client, macro);
            }
        });
    }

    public static void onMouseButton(Minecraft client, int portableButton, boolean pressed) {
        int keyCode = MacroBinding.mouse(portableButton);
        if (keyCode == -1) return;
        for (var macro : CommandKeybindConfig.get().macros) {
            if (macro.keyCode == keyCode && INPUT.update(macro, pressed, allowed(client))) run(client, macro);
        }
    }

    private static boolean allowed(Minecraft client) {
        return CommandKeybindConfig.get().enabled && client.isWindowActive() && MinecraftGuiAccess.screen(client) == null
            && client.player != null && client.getConnection() != null;
    }

    private static boolean down(Minecraft client, int code) {
        return MacroBinding.isMouse(code) ? MinecraftVersionCompat.isMouseBindingDown(client, code)
            : MinecraftVersionCompat.isKeyDown(client, code);
    }

    private static void suppressHeldInputs(Minecraft client) {
        for (var macro : CommandKeybindConfig.get().macros) INPUT.update(macro, down(client, macro.keyCode), false);
    }

    private static void run(Minecraft client, CommandKeybindConfig.Macro macro) {
        String command = macro.command.trim();
        while (command.startsWith("/")) command = command.substring(1).trim();
        if (!command.isEmpty()) client.getConnection().sendCommand(command);
    }
}
