package com.peter.peterutils.dungeons.relic;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;

import java.util.Locale;

public final class RelicPickup {
    // Cauldron relic-stand coordinates from NoammAddons 1.1.6 WitherRelic.kt.
    private static final int[][] CAULDRON_RELIC_COORDS = {
        {52, 43}, {58, 43}, {50, 45}, {60, 45}, {55, 42}
    };
    private static long lastAuraClick;
    private static long lastTriggerbotClick;

    private RelicPickup() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(RelicPickup::tick);
    }

    private static void tick(Minecraft client) {
        RelicConfig config = RelicConfig.get();
        if ((!config.auraEnabled && !config.triggerbotEnabled) || client.player == null
            || client.level == null || client.gameMode == null || MinecraftGuiAccess.screen(client) != null
            || !PeterUtilsClient.isInDungeon()) return;

        long now = System.currentTimeMillis();
        Entity target = null;
        boolean triggerbot = false;
        if (config.triggerbotEnabled && now - lastTriggerbotClick >= config.triggerbotDelayMs
            && client.hitResult instanceof EntityHitResult hit && isRelic(hit.getEntity())) {
            target = hit.getEntity();
            triggerbot = true;
        }
        if (target == null && config.auraEnabled && PeterUtilsClient.isInDragonsPhase()
            && now - lastAuraClick >= config.auraDelayMs
            && !client.player.getInventory().getItem(8).getDisplayName().getString().contains("Relic")) {
            for (Entity entity : client.level.entitiesForRendering()) {
                if (isAuraRelic(entity) && !isAtCauldron(entity)
                    && entity.position().distanceTo(client.player.position()) < config.auraRange) {
                    target = entity;
                    break;
                }
            }
        }
        if (target == null) return;

        // NoammAddons 1.1.6 sends both INTERACT_AT (midpoint) and INTERACT.
        // 26.1.2 represents both through the hit-vector packet, so send the
        // midpoint followed by the entity-origin interaction.
        client.gameMode.interact(client.player, target,
            new EntityHitResult(target, target.position().add(0.0, target.getBbHeight() / 2.0, 0.0)),
            InteractionHand.MAIN_HAND);
        client.gameMode.interact(client.player, target, new EntityHitResult(target), InteractionHand.MAIN_HAND);
        com.peter.peterutils.MinecraftVersionCompat.swingMainHand(client.player);
        if (triggerbot) lastTriggerbotClick = now;
        else lastAuraClick = now;
    }

    private static boolean isRelic(Entity entity) {
        if (!(entity instanceof ArmorStand stand) || !entity.isAlive()) return false;
        if (containsRelic(entity.getName().getString())) return true;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = stand.getItemBySlot(slot);
            if (!stack.isEmpty() && containsRelic(stack.getHoverName().getString())) return true;
        }
        return false;
    }

    private static boolean isAuraRelic(Entity entity) {
        return entity instanceof ArmorStand stand && entity.isAlive()
            && stand.getItemBySlot(EquipmentSlot.HEAD).getDisplayName().getString().contains("Relic");
    }

    private static boolean isAtCauldron(Entity entity) {
        for (int[] coords : CAULDRON_RELIC_COORDS) {
            double dx = entity.getX() - coords[0];
            double dz = entity.getZ() - coords[1];
            if (dx * dx + dz * dz < 2.25) return true;
        }
        return false;
    }

    private static boolean containsRelic(String text) {
        return text != null && text.toLowerCase(Locale.ROOT).contains("relic");
    }
}
