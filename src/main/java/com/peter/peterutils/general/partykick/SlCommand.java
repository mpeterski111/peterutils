package com.peter.peterutils.general.partykick;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

/**
 * /sl add <ign> <reason...>   - add/overwrite an entry
 * /sl remove <ign>            - remove an entry
 * /sl list                    - print the current list
 *
 * List entries show a removal tooltip and run the remove command when clicked.
 */
public class SlCommand {
    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommands.literal("sl")
                .then(ClientCommands.literal("scan").executes(ctx -> {
                    if (!PartyKickConfig.get().enabled) {
                        feedback(ctx.getSource(), "§c[PeterUtils] Enable Party Kick to scan your party.");
                        return 0;
                    }
                    boolean requested = PartyJoinKicker.requestScan();
                    feedback(ctx.getSource(), requested ? "§7[PeterUtils] Party scan queued."
                        : "§c[PeterUtils] Connect to Hypixel to scan your party.");
                    return requested ? 1 : 0;
                }))
                .then(ClientCommands.literal("add")
                    .then(ClientCommands.argument("ign", StringArgumentType.word())
                        .then(ClientCommands.argument("reason", StringArgumentType.greedyString())
                            .executes(ctx -> {
                                String ign = StringArgumentType.getString(ctx, "ign");
                                String reason = StringArgumentType.getString(ctx, "reason");
                                if (!KickListManager.validIgn(ign)) {
                                    feedback(ctx.getSource(), "§c[PeterUtils] Invalid Minecraft username.");
                                    return 0;
                                }
                                if (!KickListManager.add(ign, reason)) {
                                    feedback(ctx.getSource(), "§c[PeterUtils] Could not save the kick list.");
                                    return 0;
                                }
                                feedback(ctx.getSource(), "§a[PeterUtils] Added §f" + ign + " §ato the kick list: §f" + reason);
                                return 1;
                            })
                        )
                    )
                )
                .then(ClientCommands.literal("remove")
                    .then(ClientCommands.argument("ign", StringArgumentType.word())
                        .executes(ctx -> {
                            String ign = StringArgumentType.getString(ctx, "ign");
                            boolean existed = KickListManager.contains(ign);
                            boolean removed = existed && KickListManager.remove(ign);
                            feedback(ctx.getSource(), removed
                                ? "§a[PeterUtils] Removed §f" + ign + " §afrom the kick list"
                                : existed ? "§c[PeterUtils] Could not save the kick list."
                                    : "§c[PeterUtils] " + ign + " was not on the kick list");
                            return removed ? 1 : 0;
                        })
                    )
                )
                .then(ClientCommands.literal("list")
                    .executes(ctx -> {
                        if (KickListManager.getAll().isEmpty()) {
                            feedback(ctx.getSource(), Component.literal("§7[PeterUtils] Kick list is empty"));
                        } else {
                            feedback(ctx.getSource(), Component.literal("§6[PeterUtils] Kick list:"));
                            KickListManager.getAll().forEach((ign, reason) ->
                                feedback(ctx.getSource(), listRow(ign, reason)));
                        }
                        return 1;
                    })
                )
            )
        );
    }

    /** "§7 - [ign, hoverable/clickable to remove]§7: §f<reason>" */
    private static MutableComponent listRow(String ign, String reason) {
        MutableComponent ignComponent = Component.literal(ign).withStyle(style -> style
            .withColor(ChatFormatting.WHITE)
            .withUnderlined(true)
            .withClickEvent(new ClickEvent.RunCommand("/sl remove " + ign))
            .withHoverEvent(new HoverEvent.ShowText(Component.literal("§cClick to remove " + ign + " from the kick list")))
        );

        return Component.literal("§7 - ")
            .append(ignComponent)
            .append(Component.literal("§7: §f" + reason));
    }

    private static void feedback(FabricClientCommandSource source, String message) {
        feedback(source, Component.literal(message));
    }

    private static void feedback(FabricClientCommandSource source, Component component) {
        source.sendFeedback(component);
    }
}

