package com.peter.peterutils.general.autoclicker;

import com.carnage.modernui.input.Keybinds;
import com.mojang.blaze3d.platform.InputConstants;
import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.MinecraftVersionCompat;
import com.peter.peterutils.general.input.ToggleKey;
import com.peter.peterutils.general.notifications.ToggleNotifications;
import com.peter.peterutils.mixin.general.autoclicker.KeyMappingAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Independent Java implementation of Quoi v1.6.0's dual held-click behavior. */
public class AutoclickerClient implements ClientModInitializer {
    private static AutoclickerClient instance;
    private final ToggleKey toggleKey = new ToggleKey();
    private final HoldSession session = new HoldSession();
    private ClickLoop left;
    private ClickLoop right;
    private Object world;
    private boolean mining;
    private boolean claimedLeft;
    private boolean claimedRight;
    private boolean managingMining;

    public static boolean isPulsing() {
        return instance != null && instance.left != null && instance.left.running() && !instance.mining;
    }

    public static boolean miningInput(boolean vanilla) {
        return instance != null && instance.managingMining ? instance.mining : vanilla;
    }

    @Override
    public void onInitializeClient() {
        instance = this;
        Minecraft client = Minecraft.getInstance();
        var scheduler = new ScheduledThreadPoolExecutor(1, task -> {
            Thread thread = new Thread(task, "PeterUtils click timer");
            thread.setDaemon(true);
            return thread;
        });
        scheduler.setRemoveOnCancelPolicy(true);
        ClickLoop.Timer timer = (milliseconds, task) -> {
            var pending = scheduler.schedule(task, milliseconds, TimeUnit.MILLISECONDS);
            return () -> pending.cancel(false);
        };
        left = loop(client, timer, true);
        right = loop(client, timer, false);
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            AutoclickerConfig config = AutoclickerConfig.get();
            handleToggleKey(mc, config);
            update(mc, config);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> reset(mc));
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> ScreenEvents.remove(screen).register(closed -> {
            stopLeft(mc);
            stopRight(mc);
            var config = AutoclickerConfig.get();
            session.blockUntilRelease(bindingDown(mc, config.leftHoldKey), bindingDown(mc, config.rightHoldKey));
        }));
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            reset(mc);
            scheduler.shutdownNow();
        });
        AutoclickerCommands.register();
        AutoclickerMod.LOGGER.info("[Autoclicker] Dual queued-click engine initialized.");
    }

    private ClickLoop loop(Minecraft client, ClickLoop.Timer timer, boolean isLeft) {
        return new ClickLoop(client::execute, timer,
            () -> shouldAutoClick(client, AutoclickerConfig.get(), isLeft),
            () -> isLeft && lookingAtBreakable(client, AutoclickerConfig.get()),
            () -> {
                KeyMapping mapping = isLeft ? client.options.keyAttack : client.options.keyUse;
                KeyMapping.click(((KeyMappingAccessor) mapping).getBoundKey());
            },
            () -> AutoclickerConfig.get().clickDelayMs(isLeft));
    }

    private void handleToggleKey(Minecraft client, AutoclickerConfig config) {
        boolean down = config.toggleKeyCode != -1
            && MinecraftVersionCompat.isKeyDown(client, config.toggleKeyCode);
        if (!toggleKey.update(down, client.isWindowActive() && MinecraftGuiAccess.screen(client) == null)) return;
        config.enabled = !config.enabled;
        config.save();
        if (client.player != null) ToggleNotifications.toggle("Autoclicker", config.enabled);
    }

    private void update(Minecraft client, AutoclickerConfig config) {
        if (world != client.level) { reset(client); world = client.level; }
        if (client.player == null || client.level == null || client.gameMode == null) { reset(client); return; }
        boolean leftDown = bindingDown(client, config.leftHoldKey);
        boolean rightDown = bindingDown(client, config.rightHoldKey);
        session.update(leftDown, rightDown, MinecraftGuiAccess.screen(client) != null,
            client.isWindowActive(), client.player.getInventory().getSelectedSlot(), config.stopOnSwap);
        if (shouldAutoClick(client, config, true)) { claimedLeft = true; left.start(); } else stopLeft(client);
        if (shouldAutoClick(client, config, false)) { claimedRight = true; right.start(); } else stopRight(client);
        boolean shouldMine = left.running() && lookingAtBreakable(client, config);
        managingMining = left.running();
        if (shouldMine != mining) {
            client.options.keyAttack.setDown(shouldMine);
            mining = shouldMine;
        }
    }

    private boolean shouldAutoClick(Minecraft client, AutoclickerConfig config, boolean isLeft) {
        if (world != client.level || client.player == null) return false;
        if (config.stopOnSwap && session.changedSlot(client.player.getInventory().getSelectedSlot())) {
            session.blockUntilRelease(bindingDown(client, config.leftHoldKey), bindingDown(client, config.rightHoldKey));
            return false;
        }
        return config.enabled && (isLeft ? config.leftClickEnabled : config.rightClickEnabled)
            && session.allowed(isLeft) && shouldClick(client, config, isLeft)
            && bindingDown(client, isLeft ? config.leftHoldKey : config.rightHoldKey)
            && modifiersDown(client, isLeft ? config.leftModifiers : config.rightModifiers);
    }

    private static boolean shouldClick(Minecraft client, AutoclickerConfig config, boolean isLeft) {
        if (client.player == null || client.level == null || client.gameMode == null
            || !client.isWindowActive() || MinecraftGuiAccess.screen(client) != null) return false;
        if (config.stopWhileSneaking && client.player.isShiftKeyDown()) return false;
        ItemStack item = client.player.getMainHandItem();
        if (config.blockDungeonBreaker && skyblockField(item, "id").equals("DUNGEONBREAKER")) return false;
        if (!config.favouriteItems) return true;
        String key = heldItemKey(item);
        if (key == null) return false;
        String registryId = BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
        return config.favourites(isLeft).contains(key) || config.favourites(isLeft).contains(registryId);
    }

    private static boolean lookingAtBreakable(Minecraft client, AutoclickerConfig config) {
        if (!config.breakBlocks || client.level == null || !(client.hitResult instanceof BlockHitResult hit)
            || hit.getType() != HitResult.Type.BLOCK) return false;
        var state = client.level.getBlockState(hit.getBlockPos());
        return !state.isAir() && state.getFluidState().isEmpty();
    }

    /** Called after FastLeap and inventory controls have had first refusal. */
    public static boolean interceptMouseButton(Minecraft client, int button, boolean pressed) {
        if (instance == null) return false;
        var config = AutoclickerConfig.get();
        if (!config.enabled || MinecraftGuiAccess.screen(client) != null) return false;
        int encoded = Keybinds.mouse(MinecraftVersionCompat.portableMouseButton(button));
        boolean interceptLeft = button == InputConstants.MOUSE_BUTTON_LEFT && config.leftClickEnabled && config.leftHoldKey == encoded
            && modifiersDown(client, config.leftModifiers) && shouldClick(client, config, true);
        boolean interceptRight = button == InputConstants.MOUSE_BUTTON_RIGHT && config.rightClickEnabled && config.rightHoldKey == encoded
            && modifiersDown(client, config.rightModifiers) && shouldClick(client, config, false);
        if (pressed) {
            instance.claimedLeft |= interceptLeft;
            instance.claimedRight |= interceptRight;
        } else {
            interceptLeft |= config.leftHoldKey == encoded && instance.claimedLeft;
            interceptRight |= config.rightHoldKey == encoded && instance.claimedRight;
            if (interceptLeft) instance.stopLeft(client);
            if (interceptRight) instance.stopRight(client);
        }
        if (interceptLeft) {
            ((KeyMappingAccessor) client.options.keyAttack).setClickCount(0);
            if (!instance.mining) client.options.keyAttack.setDown(false);
        }
        if (interceptRight) {
            ((KeyMappingAccessor) client.options.keyUse).setClickCount(0);
            client.options.keyUse.setDown(false);
        }
        return interceptLeft || interceptRight;
    }

    private void stopLeft(Minecraft client) {
        boolean owned = left.running() || claimedLeft || managingMining || mining;
        left.stop();
        if (owned) {
            client.options.keyAttack.setDown(false);
            ((KeyMappingAccessor) client.options.keyAttack).setClickCount(0);
            if (mining && client.gameMode != null) client.gameMode.stopDestroyBlock();
        }
        claimedLeft = mining = managingMining = false;
    }

    private void stopRight(Minecraft client) {
        boolean owned = right.running() || claimedRight;
        right.stop();
        if (owned) ((KeyMappingAccessor) client.options.keyUse).setClickCount(0);
        claimedRight = false;
    }

    private void reset(Minecraft client) {
        if (left != null) stopLeft(client);
        if (right != null) stopRight(client);
        session.reset();
        world = null;
    }

    static boolean bindingDown(Minecraft client, int key) {
        if (key == 0) return false;
        if (key <= Keybinds.mouse(0)) {
            int portable = Keybinds.mouseButton(key);
            int button = switch (portable) {
                case 0 -> InputConstants.getKey("key.mouse.left").getValue();
                case 1 -> InputConstants.getKey("key.mouse.right").getValue();
                case 2 -> InputConstants.getKey("key.mouse.middle").getValue();
                default -> InputConstants.getKey("key.mouse.left").getValue() + portable;
            };
            return MinecraftVersionCompat.isMouseButtonDown(client, button);
        }
        return MinecraftVersionCompat.isKeyDown(client, key);
    }

    private static boolean modifiersDown(Minecraft client, int modifiers) {
        return ((modifiers & 1) == 0 || modifier(client, "shift"))
            && ((modifiers & 2) == 0 || modifier(client, "control"))
            && ((modifiers & 4) == 0 || modifier(client, "alt"));
    }

    private static boolean modifier(Minecraft client, String name) {
        return MinecraftVersionCompat.isKeyDown(client, InputConstants.getKey("key.keyboard.left." + name).getValue())
            || MinecraftVersionCompat.isKeyDown(client, InputConstants.getKey("key.keyboard.right." + name).getValue());
    }

    static String skyblockField(ItemStack item, String name) {
        var data = item.get(DataComponents.CUSTOM_DATA);
        if (data == null) return "";
        var tag = data.copyTag();
        return tag.getString(name).orElseGet(() -> tag.getCompound("ExtraAttributes")
            .flatMap(extra -> extra.getString(name)).orElse(""));
    }

    static String heldItemKey(ItemStack item) {
        if (item.isEmpty()) return null;
        String uuid = skyblockField(item, "uuid");
        if (!uuid.isBlank()) return uuid;
        String id = skyblockField(item, "id");
        if (!id.isBlank()) return id;
        return item.getHoverName().getString().replaceAll("(?i)§[0-9a-fk-or]", "");
    }

    public static void editFavourite(boolean isLeft, String action) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;
        var config = AutoclickerConfig.get();
        var entries = config.favourites(isLeft);
        String button = isLeft ? "left" : "right";
        String message;
        if (action.equals("clear")) {
            entries.clear();
            message = "Cleared the " + button + " click item list.";
        } else {
            String item = heldItemKey(client.player.getMainHandItem());
            if (item == null) { client.player.sendSystemMessage(Component.literal("[PeterUtils] Hold an item first.")); return; }
            if (action.equals("add")) {
                boolean added = !entries.contains(item);
                if (added) entries.add(item);
                message = added ? "Added held item to the " + button + " list." : "Held item is already on the " + button + " list.";
            } else message = entries.remove(item) ? "Removed held item from the " + button + " list." : "Held item is not on the " + button + " list.";
        }
        config.save();
        client.player.sendSystemMessage(Component.literal("[PeterUtils] " + message));
    }
}

