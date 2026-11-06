package com.peter.peterutils.f7.autoss;
import com.peter.peterutils.ChatMessages;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AutoSSMod implements ClientModInitializer {

    public static final Logger LOGGER = LoggerFactory.getLogger("autoss");

    @Override
    public void onInitializeClient() {
        LOGGER.info("[AutoSS] Initialised");
        AutoSSConfig.get();
        registerCommands();
        ClientTickEvents.START_CLIENT_TICK.register(client -> AutoSSLogic.get().onClientTick());
    }

    private void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {

            dispatcher.register(ClientCommands.literal("autoss")
                // /autoss — show current config
                .executes(ctx -> {
                    AutoSSConfig cfg = AutoSSConfig.get();
                    ctx.getSource().sendFeedback(ChatMessages.grey("§6AutoSS> Settings:"));
                    ctx.getSource().sendFeedback(ChatMessages.grey("  §eenabled§7:   §f" + cfg.enabled));
                    ctx.getSource().sendFeedback(ChatMessages.grey("  §edelay§7:     §f" + cfg.delay + "ms"));
                    ctx.getSource().sendFeedback(ChatMessages.grey("  §estartClicks§7: §f" + cfg.startClicks));
                    ctx.getSource().sendFeedback(ChatMessages.grey("  §estartDelay§7:  §f" + cfg.startClickDelay + " ticks"));
                    ctx.getSource().sendFeedback(ChatMessages.grey("  §enoSwing§7:   §f" + cfg.noSwing));
                    ctx.getSource().sendFeedback(ChatMessages.grey("§7Use /autoss <key> [value] to change."));
                    return 1;
                })

                // /autoss enabled          → toggle
                // /autoss enabled true|false → set explicitly
                .then(ClientCommands.literal("enabled")
                    .executes(ctx -> {
                        AutoSSConfig cfg = AutoSSConfig.get();
                        cfg.enabled = !cfg.enabled;
                        cfg.save();
                        ctx.getSource().sendFeedback(ChatMessages.grey(
                            cfg.enabled ? "§aAutoSS> Enabled" : "§cAutoSS> Disabled"
                        ));
                        return 1;
                    })
                    .then(ClientCommands.argument("value", BoolArgumentType.bool())
                        .executes(ctx -> {
                            boolean v = BoolArgumentType.getBool(ctx, "value");
                            AutoSSConfig.get().enabled = v;
                            AutoSSConfig.get().save();
                            ctx.getSource().sendFeedback(ChatMessages.grey(
                                v ? "§aAutoSS> Enabled" : "§cAutoSS> Disabled"
                            ));
                            return 1;
                        })))

                // /autoss delay <ms>
                .then(ClientCommands.literal("delay")
                    .then(ClientCommands.argument("value", IntegerArgumentType.integer(0))
                        .executes(ctx -> {
                            int v = IntegerArgumentType.getInteger(ctx, "value");
                            AutoSSConfig.get().delay = v;
                            AutoSSConfig.get().save();
                            ctx.getSource().sendFeedback(ChatMessages.grey("§aAutoSS> delay = " + v + "ms"));
                            return 1;
                        })))

                .then(ClientCommands.literal("startClicks")
                    .then(ClientCommands.argument("value", IntegerArgumentType.integer(1, 10))
                        .executes(ctx -> {
                            int v = IntegerArgumentType.getInteger(ctx, "value");
                            AutoSSConfig.get().startClicks = v;
                            AutoSSConfig.get().save();
                            ctx.getSource().sendFeedback(ChatMessages.grey("§aAutoSS> startClicks = " + v));
                            return 1;
                        })))

                .then(ClientCommands.literal("startDelay")
                    .then(ClientCommands.argument("value", IntegerArgumentType.integer(1, 25))
                        .executes(ctx -> {
                            int v = IntegerArgumentType.getInteger(ctx, "value");
                            AutoSSConfig.get().startClickDelay = v;
                            AutoSSConfig.get().save();
                            ctx.getSource().sendFeedback(ChatMessages.grey("§aAutoSS> startDelay = " + v + " ticks"));
                            return 1;
                        })))

                // /autoss noSwing          → toggle
                // /autoss noSwing true|false → set explicitly
                .then(ClientCommands.literal("noSwing")
                    .executes(ctx -> {
                        AutoSSConfig cfg = AutoSSConfig.get();
                        cfg.noSwing = !cfg.noSwing;
                        cfg.save();
                        ctx.getSource().sendFeedback(ChatMessages.grey("§aAutoSS> noSwing = " + cfg.noSwing));
                        return 1;
                    })
                    .then(ClientCommands.argument("value", BoolArgumentType.bool())
                        .executes(ctx -> {
                            boolean v = BoolArgumentType.getBool(ctx, "value");
                            AutoSSConfig.get().noSwing = v;
                            AutoSSConfig.get().save();
                            ctx.getSource().sendFeedback(ChatMessages.grey("§aAutoSS> noSwing = " + v));
                            return 1;
                        })))

                // /autoss autostart — manual trigger
                .then(ClientCommands.literal("autostart")
                    .executes(ctx -> {
                        AutoSSLogic.get().triggerAutoStart();
                        return 1;
                    }))

                // /autoss debug — toggle debug messages
                .then(ClientCommands.literal("debug")
                    .executes(ctx -> {
                        AutoSSLogic.get().toggleDebug();
                        return 1;
                    }))
            );
        });
    }
}
