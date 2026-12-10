package com.peter.peterutils.general.slotlocking;

import com.peter.peterutils.MinecraftGuiAccess;
import com.carnage.modernui.input.Keybinds;
import com.peter.peterutils.MinecraftVersionCompat;
import com.peter.peterutils.mixin.general.slotlocking.ContainerScreenAccessor;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.Locale;
import java.util.Optional;

public final class SlotLocking {
    private static Slot bindingStart;
    private static boolean waitingForRelease;

    private SlotLocking() { }

    public static void register() {
        SlotLockingConfig.get();
        ClientTickEvents.END_CLIENT_TICK.register(SlotLocking::tick);
    }

    private static void tick(Minecraft client) {
        if (!SlotLockingConfig.get().bindSlot) {
            clearBinding();
            return;
        }
        if (!waitingForRelease) return;
        int key = SlotLockingConfig.get().bindSlotKeyCode;
        if (MinecraftVersionCompat.isKeyDown(client, key)) return;
        waitingForRelease = false;
        if (MinecraftGuiAccess.screen(client) instanceof AbstractContainerScreen<?> screen) {
            finishBinding(((ContainerScreenAccessor) screen).peterutils$getHoveredSlot());
        } else {
            bindingStart = null;
        }
    }

    public static boolean keyPressed(AbstractContainerScreen<?> screen, KeyEvent event) {
        return bindPressed(screen, event.key(), event.hasShiftDown(), event.hasControlDown(), event.hasAltDown());
    }

    public static boolean mousePressed(AbstractContainerScreen<?> screen, MouseButtonInfo event) {
        int button = MinecraftVersionCompat.portableMouseButton(event.button());
        return button >= 0 && bindPressed(screen, Keybinds.mouse(button),
            event.hasShiftDown(), event.hasControlDown(), event.hasAltDown());
    }

    private static boolean bindPressed(AbstractContainerScreen<?> screen, int code, boolean shift,
                                       boolean control, boolean alt) {
        Slot hovered = ((ContainerScreenAccessor) screen).peterutils$getHoveredSlot();
        if (hovered == null) return false;
        SlotLockingConfig config = SlotLockingConfig.get();

        if (config.lockItem && code == config.lockItemKeyCode && shift) {
            Optional<String> uuid = skyblockUuid(hovered.getItem());
            if (uuid.isEmpty()) return false;
            String value = uuid.get();
            if (!config.lockedUuids.remove(value)) config.lockedUuids.add(value);
            config.save();
            success();
            return true;
        }
        if (config.bindSlot && code == config.bindSlotKeyCode
            && !shift && !control && !alt
            && hovered.container instanceof Inventory) {
            bindingStart = hovered;
            waitingForRelease = true;
            return true;
        }
        return false;
    }

    private static void finishBinding(Slot end) {
        Slot start = bindingStart;
        bindingStart = null;
        if (start == null) return;
        SlotLockingConfig config = SlotLockingConfig.get();
        int startIndex = start.getContainerSlot();
        if (!config.bindSlot) return;
        if (end != null && end.container instanceof Inventory && end != start
            && Inventory.isHotbarSlot(startIndex) != Inventory.isHotbarSlot(end.getContainerSlot())) {
            int hotbar = Inventory.isHotbarSlot(startIndex) ? startIndex : end.getContainerSlot();
            int inventory = Inventory.isHotbarSlot(startIndex) ? end.getContainerSlot() : startIndex;
            config.boundSlots.removeIf(pair -> pair.inventory() == inventory);
            config.boundSlots.add(new SlotLockingConfig.BoundSlot(hotbar, inventory));
            config.save();
            success();
            return;
        }
        if (end != null && end.container instanceof Inventory) {
            int index = end.getContainerSlot();
            if (config.boundSlots.removeIf(pair -> pair.hotbar() == index || pair.inventory() == index)) {
                config.save();
                success();
            }
        }
    }

    public static boolean interceptContainerInput(int slotNumber, ContainerInput action) {
        Minecraft client = Minecraft.getInstance();
        if (!(MinecraftGuiAccess.screen(client) instanceof AbstractContainerScreen<?> screen) || slotNumber < 0
            || slotNumber >= screen.getMenu().slots.size()) return false;
        Slot slot = screen.getMenu().getSlot(slotNumber);
        SlotLockingConfig config = SlotLockingConfig.get();

        if (config.bindSlot && action == ContainerInput.QUICK_MOVE && slot.container instanceof Inventory) {
            int index = slot.getContainerSlot();
            for (SlotLockingConfig.BoundSlot pair : config.boundSlots) {
                if (pair.hotbar() == index || pair.inventory() == index) {
                    if (client.gameMode != null && client.player != null)
                        client.gameMode.handleContainerInput(screen.getMenu().containerId, slotNumber,
                            pair.hotbar(), ContainerInput.SWAP, client.player);
                    return true;
                }
            }
        }

        if (!config.lockItem || !isUuidLocked(slot.getItem())) return false;
        boolean destructive = action == ContainerInput.THROW;
        if (!destructive && isSellTradeOrSalvage(screen)) {
            destructive = action == ContainerInput.PICKUP || action == ContainerInput.QUICK_MOVE
                || action == ContainerInput.SWAP || action == ContainerInput.QUICK_CRAFT
                || action == ContainerInput.PICKUP_ALL;
        }
        if (!destructive) return false;
        protectedMessage(slot.getItem());
        return true;
    }

    public static boolean blockHotbarDrop(ItemStack stack) {
        if (!SlotLockingConfig.get().lockItem || !isUuidLocked(stack)) return false;
        protectedMessage(stack);
        return true;
    }

    private static boolean isSellTradeOrSalvage(AbstractContainerScreen<?> screen) {
        String title = screen.getTitle().getString();
        if (title.contains("Salvage Item")) return true;
        int size = screen.getMenu().slots.size();
        if (size < 9) return false;
        for (Slot slot : screen.getMenu().slots) {
            String name = slot.getItem().getHoverName().getString();
            if (name.equals("Sell Item") || name.equals("⇦ Your stuff")) return true;
        }
        return false;
    }

    public static void renderSlot(GuiGraphicsExtractor graphics, AbstractContainerScreen<?> screen, Slot slot) {
        if (!SlotLockingConfig.get().lockItem || !isUuidLocked(slot.getItem())) return;
        // Inventory contents are already rendered in a pose translated by leftPos/topPos.
        // Slot-local coordinates keep the marker attached to this specific item.
        renderLockStar(graphics, slot.x, slot.y);
    }

    /** A clean, reduced-size font star that does not cover the item art. */
    public static void renderLockStar(GuiGraphicsExtractor graphics, int x, int y) {
        int color = 0xFF000000 | (SlotLockingConfig.get().starRgb & 0xFFFFFF);
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(0.7F, 0.7F);
        graphics.text(Minecraft.getInstance().font, "★", 0, -1, color, true);
        graphics.pose().popMatrix();
    }

    public static void renderBindings(GuiGraphicsExtractor graphics, AbstractContainerScreen<?> screen,
                                      int mouseX, int mouseY) {
        if (!SlotLockingConfig.get().bindSlot) return;
        ContainerScreenAccessor accessor = (ContainerScreenAccessor) screen;
        Slot hovered = accessor.peterutils$getHoveredSlot();
        int offsetX = accessor.peterutils$getLeftPos();
        int offsetY = accessor.peterutils$getTopPos();
        int mode = Math.max(0, Math.min(2, SlotLockingConfig.get().bindRenderMode));
        for (SlotLockingConfig.BoundSlot pair : SlotLockingConfig.get().boundSlots) {
            Slot hotbar = findInventorySlot(screen, pair.hotbar());
            Slot inventory = findInventorySlot(screen, pair.inventory());
            if (hotbar == null || inventory == null) continue;
            boolean pairHovered = hovered == hotbar || hovered == inventory;
            if ((mode == 1 || mode == 2) && !pairHovered) continue;
            int color = pairHovered ? 0xFF00FF00 : 0xC0A0F000;
            if (mode != 1) {
                drawBoundBox(graphics, hotbar, offsetX, offsetY, color);
                drawBoundBox(graphics, inventory, offsetX, offsetY, color);
            }
            drawBindingLine(graphics, hotbar, inventory, offsetX, offsetY, color);
        }
        if (bindingStart != null) {
            drawBoundBox(graphics, bindingStart, offsetX, offsetY, 0xFF00FF00);
            if (hovered != null && hovered.container instanceof Inventory
                && Inventory.isHotbarSlot(hovered.getContainerSlot()) != Inventory.isHotbarSlot(bindingStart.getContainerSlot())) {
                drawBoundBox(graphics, hovered, offsetX, offsetY, 0xFF00FF00);
                drawBindingLine(graphics, bindingStart, hovered, offsetX, offsetY, 0xFF00FF00);
            } else {
                drawLine(graphics, bindingStart.x + offsetX + 8, bindingStart.y + offsetY + 8,
                    mouseX, mouseY, 0xFF00FF00);
            }
        }
    }

    private static Slot findInventorySlot(AbstractContainerScreen<?> screen, int inventoryIndex) {
        for (Slot slot : screen.getMenu().slots)
            if (slot.container instanceof Inventory && slot.getContainerSlot() == inventoryIndex) return slot;
        return null;
    }

    private static void drawBoundBox(GuiGraphicsExtractor graphics, Slot slot, int offsetX, int offsetY, int color) {
        graphics.outline(slot.x + offsetX, slot.y + offsetY, 16, 16, color);
    }

    private static void drawBindingLine(GuiGraphicsExtractor graphics, Slot first, Slot second,
                                        int offsetX, int offsetY, int color) {
        drawLine(graphics, first.x + offsetX + 8, first.y + offsetY + 8,
            second.x + offsetX + 8, second.y + offsetY + 8, color);
    }

    private static void drawLine(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int color) {
        int dx = Math.abs(x1 - x0), sx = x0 < x1 ? 1 : -1;
        int dy = -Math.abs(y1 - y0), sy = y0 < y1 ? 1 : -1;
        int error = dx + dy;
        while (true) {
            graphics.fill(x0, y0, x0 + 1, y0 + 1, color);
            if (x0 == x1 && y0 == y1) break;
            int twice = error * 2;
            if (twice >= dy) { error += dy; x0 += sx; }
            if (twice <= dx) { error += dx; y0 += sy; }
        }
    }

    public static void clearBinding() {
        bindingStart = null;
        waitingForRelease = false;
    }

    public static boolean isUuidLocked(ItemStack stack) {
        return skyblockUuid(stack).map(value -> SlotLockingConfig.get().lockedUuids.contains(value)).orElse(false);
    }

    private static Optional<String> skyblockUuid(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return Optional.empty();
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || data.isEmpty()) return Optional.empty();
        CompoundTag root = data.copyTag();
        String uuid = root.getString("uuid").orElse(null);
        if (uuid == null) uuid = root.getCompound("ExtraAttributes").flatMap(tag -> tag.getString("uuid")).orElse(null);
        if (uuid == null || uuid.isBlank()) return Optional.empty();
        return Optional.of(uuid.replace("-", "").toLowerCase(Locale.ROOT));
    }

    private static void protectedMessage(ItemStack stack) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            client.player.sendSystemMessage(Component.literal("PeterUtils protected your item: ")
                .withColor(0xFF5555).append(stack.getHoverName()));
            client.player.playSound(SoundEvents.VILLAGER_NO, 1.0F, 1.0F);
        }
    }

    private static void success() {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) client.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F, 1.0F);
    }
}
