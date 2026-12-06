package com.peter.peterutils;

import com.peter.peterutils.dungeons.m4macro.M4MacroClient;
import com.peter.peterutils.f7.autoss.AutoSSMod;
import com.peter.peterutils.general.hidetooltip.HideTooltipMod;
import com.peter.peterutils.general.autoclicker.AutoclickerClient;
import com.peter.peterutils.general.blockbreaksound.BlockBreakSoundClient;
import com.peter.peterutils.general.partykick.KickListManager;
import com.peter.peterutils.general.partykick.PartyJoinKicker;
import com.peter.peterutils.general.partykick.SlCommand;
import com.peter.peterutils.f7.terminaltimes.TerminalTimes;
import com.peter.peterutils.dungeons.fastleap.FastLeapConfig;
import com.peter.peterutils.dungeons.fastleap.FastLeapManager;
import com.peter.peterutils.dungeons.fastleap.PartyRoleTracker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Single entrypoint for the merged mod. Each feature keeps its own init
 * logic exactly as it was in its standalone mod - this class just calls
 * all of them instead of Fabric loading separate mods, and registers the
 * /peterutils command to open the settings GUI directly (no Mod Menu
 * dependency required).
 */
public class PeterUtilsClient implements ClientModInitializer {

    public static final String MOD_ID = "peterutils";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    // Set to true by the command; consumed on the next end-of-tick, which is
    // strictly after ChatScreen has already run its own setScreen(null) close
    // logic for this keypress. Opening synchronously inside the command (or
    // via client.execute(), which can still land before chat's own close
    // call depending on ordering) gets immediately stomped by chat closing
    // itself right after dispatch. Waiting for the NEXT end-of-tick
    // guarantees chat's close has already happened.
    private static final AtomicBoolean OPEN_REQUESTED = new AtomicBoolean(false);
    private static final AtomicBoolean HUD_OPEN_REQUESTED = new AtomicBoolean(false);
    private static final AtomicBoolean MACROS_OPEN_REQUESTED = new AtomicBoolean(false);

    private static FastLeapConfig fastLeapConfig;
    private static PartyRoleTracker partyRoleTracker;
    private static FastLeapManager fastLeapManager;
    private static int fastLeapTickCounter = 0;

    @Override
    public void onInitializeClient() {
        LOGGER.info("[PeterUtils] Initializing merged mod...");

        new M4MacroClient().onInitializeClient();
        new HideTooltipMod().onInitializeClient();
        new AutoSSMod().onInitializeClient();
        new AutoclickerClient().onInitializeClient();
        com.peter.peterutils.general.commandkeybind.CommandKeybind.register();
        com.peter.peterutils.general.slotlocking.SlotLocking.register();
        BlockBreakSoundClient.register();
        // ScoreboardMover temporarily disabled — 26.1 mapping issues (Gui.render,
        // Window.getWindow) not yet fixed. Re-add the init call above once resolved.

        KickListManager.load();
        SlCommand.register();
        PartyJoinKicker.register();
        TerminalTimes.register();
        com.peter.peterutils.f7.lightshelper.LightsHelper.register();
        com.peter.peterutils.f7.termreminder.TermReminder.register();
        com.peter.peterutils.f7.storm.StormAlerts.register();
        com.peter.peterutils.f7.storm.StormTimer.register();
        com.peter.peterutils.general.freelook.Freelook.register();
        com.peter.peterutils.dungeons.invincibility.InvincibilityTimers.register();
        com.peter.peterutils.dungeons.relic.RelicPickup.register();
        com.peter.peterutils.dungeons.relic.RelicTimer.register();
        com.peter.peterutils.f7.dragons.DragonTimers.register();
        com.peter.peterutils.f7.dragons.DragonHealth.register();
        com.peter.peterutils.dungeons.secrettimers.SecretTimers.register();
        com.peter.peterutils.dungeons.warpcooldown.WarpCooldown.register();
        com.peter.peterutils.dungeons.starmob.StarMobEsp.register();
        com.peter.peterutils.dungeons.highlight.RoomHighlights.register();
        com.peter.peterutils.dungeons.highlight.DungeonHighlights.register();

        fastLeapConfig = FastLeapConfig.load();
        partyRoleTracker = new PartyRoleTracker(fastLeapConfig);
        fastLeapManager = new FastLeapManager(fastLeapConfig, partyRoleTracker);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (fastLeapTickCounter++ % 20 == 0) { // ~once/sec
                partyRoleTracker.refreshState(client);
            }
        });

        registerCommand();
        registerScreenOpener();

        LOGGER.info("[PeterUtils] All features initialized.");
    }

    public static FastLeapConfig getFastLeapConfig() {
        return fastLeapConfig;
    }

    public static void handleFastLeapChat(String message) {
        Minecraft client = Minecraft.getInstance();
        if (partyRoleTracker == null || !client.isSameThread()) return;
        partyRoleTracker.onGameMessage(message);
    }

    public static FastLeapManager getFastLeapManager() {
        return fastLeapManager;
    }

    public static boolean isInDungeon() {
        return partyRoleTracker != null && partyRoleTracker.isInDungeon();
    }

    public static boolean isMasterSeven(Minecraft client) {
        return partyRoleTracker != null && partyRoleTracker.isMasterSeven(client);
    }

    public static boolean isInDragonsPhase() {
        return partyRoleTracker != null && "P5".equals(partyRoleTracker.getCurrentPhase());
    }

    public static boolean isBossStarted() {
        return partyRoleTracker != null && partyRoleTracker.isBossStarted();
    }

    private void registerCommand() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommands.literal("peterutils")
                .executes(ctx -> {
                    LOGGER.info("[PeterUtils] /peterutils command executed! Requesting screen open on next tick.");
                    OPEN_REQUESTED.set(true);
                    return 1;
                })
            );
            dispatcher.register(ClientCommands.literal("pu")
                .executes(ctx -> {
                    LOGGER.info("[PeterUtils] /pu command executed! Requesting screen open on next tick.");
                    OPEN_REQUESTED.set(true);
                    return 1;
                })
                .then(ClientCommands.literal("hud").executes(ctx -> {
                    HUD_OPEN_REQUESTED.set(true);
                    return 1;
                }))
                .then(ClientCommands.literal("macros").executes(ctx -> {
                    MACROS_OPEN_REQUESTED.set(true);
                    return 1;
                }))
            );
            dispatcher.register(ClientCommands.literal("pa")
                .executes(ctx -> {
                    LOGGER.info("[PeterUtils] /pa command executed! Requesting screen open on next tick.");
                    OPEN_REQUESTED.set(true);
                    return 1;
                })
                .then(ClientCommands.literal("hud").executes(ctx -> {
                    HUD_OPEN_REQUESTED.set(true);
                    return 1;
                }))
                .then(ClientCommands.literal("macros").executes(ctx -> {
                    MACROS_OPEN_REQUESTED.set(true);
                    return 1;
                }))
            );
        });
    }

    private void registerScreenOpener() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (MACROS_OPEN_REQUESTED.compareAndSet(true, false)) {
                MinecraftGuiAccess.setScreen(client, new MultiChatMacrosScreen());
                return;
            }
            if (HUD_OPEN_REQUESTED.compareAndSet(true, false)) {
                MinecraftGuiAccess.setScreen(client, new PeterUtilsHudScreen());
                return;
            }
            if (OPEN_REQUESTED.compareAndSet(true, false)) {
                try {
                    LOGGER.info("[PeterUtils] Opening config screen now. Current screen before open: {}",
                        MinecraftGuiAccess.screen(client) == null ? "null" : MinecraftGuiAccess.screen(client).getClass().getName());
                    MinecraftGuiAccess.setScreen(client, PeterUtilsConfigScreen.create(null));
                    LOGGER.info("[PeterUtils] setScreen call completed. Current screen after open: {}",
                        MinecraftGuiAccess.screen(client) == null ? "null" : MinecraftGuiAccess.screen(client).getClass().getName());
                } catch (Throwable t) {
                    LOGGER.error("[PeterUtils] Exception while opening config screen!", t);
                }
            }
        });
    }
}
