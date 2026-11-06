package com.peter.peterutils.dungeons.fastleap;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsClient;
import com.peter.peterutils.ChatMessages;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents; // confirmed working — already used by PeterUtilsClient for partyRoleTracker.refreshState
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents; // not flagged as broken in your log, left as-is — but VERIFY since Fabric API also renamed some classes on 26.1 (see fabricmc.net/2026/03/14/261.html); if this errors in the full log, check the Fabric API migration map for its new name
import net.minecraft.client.Minecraft; // was: net.minecraft.client.MinecraftClient — confirmed via your ScoreboardLayoutScreen.java already using Minecraft.getInstance()
import net.minecraft.client.gui.screens.inventory.ContainerScreen; // was: client.gui.screen.ingame.GenericContainerScreen — confirmed via Mojang mapping docs
import net.minecraft.network.chat.Component; // was: net.minecraft.text.Text — confirmed via Mojang mapping docs
import net.minecraft.world.InteractionHand; // for InteractionHand.MAIN_HAND — avoids needing a getActiveHand()-equivalent method
import net.minecraft.world.inventory.AbstractContainerMenu; // was: screen.ScreenHandler
import net.minecraft.world.inventory.ContainerInput; // was: ClickType — CONFIRMED via IntelliJ: real enum with PICKUP, QUICK_MOVE, SWAP, CLONE, THROW, QUICK_CRAFT, PICKUP_ALL constants
import net.minecraft.world.inventory.Slot; // was: screen.slot.Slot
import net.minecraft.world.item.ItemStack; // was: item.ItemStack

/**
 * Drives the "left click instead of right click" automation:
 *   1. Left-click is intercepted (see FastLeapMixin) while holding the Spirit
 *      Leap item and a valid target is known (per FastLeapConfig.phaseRoleMap
 *      for the current boss phase, resolved to an IGN via PartyRoleTracker).
 *   2. We programmatically perform the normal right-click "use item" action,
 *      which opens Hypixel's server-side teleport menu.
 *   3. As soon as the menu screen appears, we hide it immediately by writing
 *      Minecraft.screen = null DIRECTLY (a plain public field — confirmed
 *      readable as such already in PeterUtilsClient.java) instead of calling
 *      setScreen(null). setScreen() runs the screen's removal/close hooks,
 *      which send a close-window packet to the server; a direct field write
 *      skips that, so the menu stays open server-side and clickable, but
 *      nothing ever renders for you.
 *   4. The menu's slots are usually still EMPTY the instant it opens — the
 *      open-screen packet doesn't carry item data, which streams in slightly
 *      later. So rather than one scan at open, we poll the same slot list
 *      every client tick (ClientTickEvents.END_CLIENT_TICK, the same event
 *      already proven working for PartyRoleTracker.refreshState) until a
 *      match appears or PENDING_TIMEOUT_MS elapses, then click it exactly
 *      like a manual pick.
 *   5. The server closes the menu itself after the teleport click, same as
 *      the manual flow — we don't force-close it, to avoid desyncs.
 *
 * NOTE: matching is done against the stack's display name containing the
 * target IGN. I don't know the exact head/lore format Hypixel uses for this
 * menu, so this is still loose substring matching — tighten if it ever
 * clicks the wrong slot.
 */
public class FastLeapManager {

    private final FastLeapConfig config;
    private final PartyRoleTracker tracker;

    /** Set right before we open the menu; cleared once handled or on timeout. */
    private String pendingTargetIgn = null;
    private long pendingSince = 0L;
    private static final long PENDING_TIMEOUT_MS = 3000L;

    /** Set once the menu itself has actually opened; drives the per-tick poll. */
    private AbstractContainerMenu pendingMenu = null;
    private boolean clicked;

    /**
     * True only from the moment tryFastLeap fires until the FIRST
     * ContainerScreen opens afterward — NOT for the whole polling window.
     * Bug found on review: the previous version kept intercepting screens as
     * long as pendingTargetIgn was non-null, which stayed true for the full
     * 3-second timeout. That meant ANY container screen opened for ANY reason
     * (a genuine manual right-click on something else entirely) during that
     * window got hijacked and hidden too — not just the one FastLeap itself
     * opened. This flag narrows the hijack window to "the very next screen
     * open right after our own simulated click," full stop.
     */
    private boolean awaitingMenuOpen = false;

    /**
     * Debounce so a burst of rapid left-click presses collapses into a single
     * FastLeap attempt. Confirmed from a real log: the "Autoclicker" module
     * (its own left-click CPS pulser) fires many genuine, individually-real
     * GLFW_PRESS events per second while the button is held for combat, and
     * each one was independently re-triggering tryFastLeap — reopening and
     * re-hiding the menu dozens of times a second, which also meant it kept
     * intercepting menu-open events that landed while you were doing
     * something else (e.g. right-clicking a different item) at the same time.
     */
    private long lastAttemptMs = 0L;
    private static final long ATTEMPT_COOLDOWN_MS = 700L;

    public FastLeapManager(FastLeapConfig config, PartyRoleTracker tracker) {
        this.config = config;
        this.tracker = tracker;
        registerScreenListener();
        registerSlotPoller();
    }

    /**
     * Call from the mouse mixin when left-click is pressed while holding the
     * Spirit Leap item. Returns true if it handled the click (i.e. the vanilla
     * attack action should be cancelled), false if there's no known target and
     * the click should fall through to normal behavior.
     */
    public boolean tryFastLeap(Minecraft client) {
        if (!config.enabled) return false;
        if (client.player == null || client.gameMode == null) return false;
        if (pendingTargetIgn != null) {
            if (System.currentTimeMillis() - pendingSince <= PENDING_TIMEOUT_MS) return true;
            pendingTargetIgn = null;
            pendingMenu = null;
            awaitingMenuOpen = false;
        }

        long now = System.currentTimeMillis();
        if (now - lastAttemptMs < ATTEMPT_COOLDOWN_MS) {
            // Swallow this click silently (still cancel vanilla attack via the
            // `true` return) rather than starting a whole new open/hide cycle —
            // this is what collapses an Autoclicker-driven burst of presses
            // into a single attempt instead of dozens per second.
            return true;
        }
        lastAttemptMs = now;

        tracker.refreshState(client);
        if (!tracker.isInDungeon()) {
            debug("not in a dungeon — ignoring left-click");
            if (client.player != null) {
                client.player.sendSystemMessage(
                    Component.literal("You are not currently in a dungeon to use Fastleap"));
            }
            return false;
        }

        String target = tracker.getCurrentTargetIgn();
        if (target == null) {
            PeterUtilsClient.LOGGER.info("[FastLeap] No target: phase={}, selected={}, detected={}",
                tracker.getCurrentPhase(), tracker.getTargetClassForCurrentPhase(), tracker.describeRoles());
            if (tracker.localPlayerHasTargetClass()) {
                client.player.sendSystemMessage(ChatMessages.grey("PA> FastLeap: " + tracker.getCurrentPhase()
                    + " is set to " + tracker.getTargetClassForCurrentPhase()
                    + ", your own class. Select a teammate's class in /pa."));
                return true;
            }
            target = "@class:" + tracker.getTargetClassForCurrentPhase();
        }

        debug("targeting " + target + " (phase " + tracker.getCurrentPhase()
            + ", class " + tracker.getTargetClassForCurrentPhase() + ") — opening menu");

        pendingTargetIgn = target;
        PeterUtilsClient.LOGGER.info("[FastLeap] Attempt: phase={}, selected={}, target={}, detected={}",
            tracker.getCurrentPhase(), tracker.getTargetClassForCurrentPhase(), target, tracker.describeRoles());
        clicked = false;
        pendingSince = System.currentTimeMillis();
        awaitingMenuOpen = true;

        // Trigger the normal right-click use action to open the server menu.
        if (client.gameMode != null && client.player != null) {
            client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
        }
        return true;
    }

    private void debug(String message) {
        if (config.debug) {
            PeterUtilsClient.LOGGER.info("[FastLeap] " + message);
        }
    }

    private void registerScreenListener() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!awaitingMenuOpen) return; // not our screen — leave it alone entirely
            if (System.currentTimeMillis() - pendingSince > PENDING_TIMEOUT_MS) {
                debug("pending target timed out before a menu opened");
                awaitingMenuOpen = false;
                pendingTargetIgn = null;
                if (client.player != null) client.player.sendSystemMessage(ChatMessages.grey("PA> FastLeap: leap menu did not open. Check the leap item's cooldown."));
                return;
            }
            if (!(screen instanceof ContainerScreen containerScreen)) return; // was: GenericContainerScreen
            if (!screen.getTitle().getString().toLowerCase(java.util.Locale.ROOT).contains("leap")) return;

            debug("menu opened for " + pendingTargetIgn + " — hiding it and polling for the item");
            chatDebug(client, "menu opened for " + pendingTargetIgn + " — polling for the item");

            // Stop listening for screen-opens the instant we've captured ours —
            // this is what prevents a later, unrelated screen (opened by you
            // doing something else entirely while polling continues) from
            // being hijacked too.
            awaitingMenuOpen = false;

            // VERIFY: getScreenHandler() -> getMenu() is the standard Mojang rename for
            // this accessor on AbstractContainerScreen; not directly confirmed for your build.
            pendingMenu = containerScreen.getMenu();

            // Replace only the client display; do not send a close-container packet.
            HiddenLeapScreen hidden = new HiddenLeapScreen();
            hidden.init(scaledWidth, scaledHeight);
            MinecraftGuiAccess.setScreen(client, hidden);
            client.mouseHandler.grabMouse();
        });
    }

    /**
     * Polls the pending menu's slots once per client tick until the target's
     * item actually shows up (item data arrives slightly after the menu opens,
     * so a single scan right at open time reliably finds nothing) or the
     * overall timeout elapses.
     */
    private void registerSlotPoller() {
        ClientTickEvents.END_CLIENT_TICK.register(this::processPendingMenu);
    }

    public void processPendingMenu(Minecraft client) {
            if (client.player == null || client.gameMode == null) {
                pendingMenu = null;
                pendingTargetIgn = null;
                awaitingMenuOpen = false;
                return;
            }
            // Expire a stale "armed" state on elapsed time alone, not just
            // reactively inside the screen-open handler. Bug found on review:
            // if a left-click attempt called useItem() but no screen ever
            // actually opened from it (lag, item on cooldown, etc.),
            // awaitingMenuOpen stayed true forever, waiting for the NEXT
            // screen-open event to reset it — which meant a much later,
            // completely unrelated manual right-click could still get
            // hijacked and immediately hidden using stale target data.
            if (awaitingMenuOpen && pendingMenu == null
                    && System.currentTimeMillis() - pendingSince > PENDING_TIMEOUT_MS) {
                debug("awaiting-menu state expired with no screen ever opening — clearing stale state");
                awaitingMenuOpen = false;
                pendingTargetIgn = null;
                client.player.sendSystemMessage(ChatMessages.grey("PA> FastLeap: leap menu did not open. Check the leap item's cooldown."));
            }

            if (pendingMenu == null || pendingTargetIgn == null) return;
            // The server-owned menu supplies the authoritative slots/state ID.
            if (client.player.containerMenu.containerId == pendingMenu.containerId) {
                pendingMenu = client.player.containerMenu;
            }

            if (System.currentTimeMillis() - pendingSince > PENDING_TIMEOUT_MS) {
                debug("no slot matched " + pendingTargetIgn + " within timeout — giving up silently"
                    + " (menu was hidden, so nothing is left open on screen)");
                chatDebug(client, "TIMEOUT — no slot matched \"" + pendingTargetIgn + "\" (menu was hidden)");
                // Dump whatever was actually in the menu so we can see real item
                // names without un-hiding it — helps diagnose a bad match pattern.
                StringBuilder dump = new StringBuilder();
                for (int i = 0; i < pendingMenu.slots.size(); i++) {
                    ItemStack stack = pendingMenu.slots.get(i).getItem();
                    if (!stack.isEmpty()) {
                        dump.append(i).append(":\"").append(stack.getHoverName().getString()).append("\" ");
                    }
                }
                chatDebug(client, "slot contents were (" + pendingMenu.slots.size() + " total slots): "
                    + (dump.length() == 0 ? "(all empty)" : dump.toString()));
                client.player.sendSystemMessage(ChatMessages.grey(clicked
                    ? "PA> FastLeap: server did not finish the leap to " + pendingTargetIgn + "."
                    : "PA> FastLeap: could not find " + pendingTargetIgn + " in the leap menu (" + tracker.getCurrentPhase() + ", " + tracker.getTargetClassForCurrentPhase() + ")."));
                if (MinecraftGuiAccess.screen(client) instanceof HiddenLeapScreen screen) screen.onClose();
                pendingMenu = null;
                pendingTargetIgn = null;
                return;
            }

            AbstractContainerMenu handler = pendingMenu;
            // Opening and slot packets can arrive separately. Wait for the matching
            // active menu instead of abandoning the captured menu during that gap.
            if (client.player.containerMenu.containerId != handler.containerId) return;
            if (clicked) return;
            String target = pendingTargetIgn;

            for (int i = 0; i < handler.slots.size(); i++) {
                Slot slot = handler.slots.get(i); // was: handler.getSlot(i)
                if (slot.container == client.player.getInventory()) continue;
                ItemStack stack = slot.getItem(); // was: slot.getStack()
                if (stack.isEmpty()) continue;

                String name = stack.getHoverName().getString(); // was: stack.getName().getString()
                StringBuilder targetText = new StringBuilder(name);
                var lore = stack.get(net.minecraft.core.component.DataComponents.LORE);
                if (lore != null) for (Component line : lore.lines()) targetText.append(' ').append(line.getString());
                if (target.startsWith("@class:")) {
                    if (!stack.is(net.minecraft.world.item.Items.PLAYER_HEAD)) continue;
                    String plain = targetText.toString().replaceAll("(?i)\\u00a7[0-9a-fk-or]", "");
                    String className = target.substring(7);
                    if (!java.util.regex.Pattern.compile("(?i)\\b" + java.util.regex.Pattern.quote(className)
                        + "\\b").matcher(plain).find()) continue;
                    String visibleName = name.replaceAll("(?i)\\u00a7[0-9a-fk-or]", "")
                        .replaceAll("\\[[^]]*]", "").trim();
                    var ignMatcher = java.util.regex.Pattern.compile("^([A-Za-z0-9_]{1,16})(?:\\s|$)").matcher(visibleName);
                    if (!ignMatcher.find()) continue;
                    String candidate = ignMatcher.group(1);
                    if (candidate.equalsIgnoreCase(client.player.getName().getString())) continue;
                    target = candidate;
                    pendingTargetIgn = candidate;
                }
                if (java.util.regex.Pattern.compile("(?i)(?<![A-Za-z0-9_])" + java.util.regex.Pattern.quote(target)
                    + "(?![A-Za-z0-9_])").matcher(targetText.toString().replaceAll("(?i)\\u00a7[0-9a-fk-or]", "")).find()) {
                    debug("matched slot " + i + " (" + name + ") — clicking");
                    chatDebug(client, "MATCHED slot " + i + ": \"" + name + "\" — clicking");
                    // CONFIRMED via IntelliJ: MultiPlayerGameMode#handleContainerInput(
                    //   int containerId, int slotNum, int buttonNum, ContainerInput containerInput, Player player)
                    clicked = true;
                    client.gameMode.handleContainerInput(
                        handler.containerId, slot.index, 0, ContainerInput.PICKUP, client.player);
                    if (config.showLeapMessage) {
                        client.player.sendSystemMessage(ChatMessages.grey("PA> Fastleaping to " + target));
                    }
                    pendingMenu = null;
                    pendingTargetIgn = null;
                    awaitingMenuOpen = false;
                    if (MinecraftGuiAccess.screen(client) instanceof HiddenLeapScreen screen) screen.onClose();
                    return;
                }
            }
            // Not found yet this tick — keep polling until timeout.
    }

    /** Sends a debug message straight to chat (in addition to the log) so it's visible without alt-tabbing. */
    private void chatDebug(Minecraft client, String message) {
        if (config.debug && client.player != null) {
            client.player.sendSystemMessage(Component.literal("§b[FastLeap] §7" + message));
        }
    }
}


