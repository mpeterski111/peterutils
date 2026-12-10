package com.peter.peterutils.general.autoclicker;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;

public final class AutoclickerCommands {
    private AutoclickerCommands() { }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            for (String root : new String[]{"pu", "pa", "peterutils"}) {
                var command = ClientCommands.literal("autoclicker");
                for (String action : new String[]{"add", "remove", "clear"}) {
                    var operation = ClientCommands.literal(action);
                    for (String button : new String[]{"left", "right"}) {
                        operation.then(ClientCommands.literal(button).executes(context -> {
                            AutoclickerClient.editFavourite(button.equals("left"), action);
                            return 1;
                        }));
                    }
                    command.then(operation);
                }
                dispatcher.register(ClientCommands.literal(root).then(command));
            }
        });
    }
}
