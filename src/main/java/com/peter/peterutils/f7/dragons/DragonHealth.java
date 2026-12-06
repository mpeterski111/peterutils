package com.peter.peterutils.f7.dragons;

import com.peter.peterutils.MinecraftGuiAccess;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Health tracking and presentation adapted from NoammAddons.
// Original author: Noamm9 and contributors. License: CC0-1.0.
public final class DragonHealth {

    private record HealthLabel(
            EnderDragon entity,
            String text,
            int color
    ) {}

    private static final Map<Integer, EnderDragon> tracked = new HashMap<>();
    private static final DragonHealthValues healthValues = new DragonHealthValues();

    private static ClientLevel trackedLevel;
    private static volatile List<HealthLabel> labels = List.of();
    private static boolean registered;
    private static boolean displaying;

    private DragonHealth() {}

    public static void register() {
        if (registered) return;
        registered = true;
        ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            syncWorld(world);
            if (entity instanceof EnderDragon dragon) trackLoaded(dragon);
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (world == trackedLevel) tracked.remove(entity.getId(), entity);
        });
        ClientTickEvents.END_CLIENT_TICK.register(
                DragonHealth::refresh
        );

        LevelRenderEvents.COLLECT_SUBMITS.register(
                DragonHealth::renderWorld
        );
    }

    private static void syncWorld(ClientLevel world) {
        if (trackedLevel == world) return;

        trackedLevel = world;
        tracked.clear();
        healthValues.clear();
        labels = List.of();
        displaying = false;
    }

    private static void trackLoaded(EnderDragon dragon) {
        tracked.put(dragon.getId(), dragon);
        healthValues.loaded(dragon.getId(), dragon.getHealth());
    }

    public static void onSpawn(Minecraft client, ClientboundAddEntityPacket packet) {
        syncWorld(client.level);
        if (EnderDragon.class.isAssignableFrom(packet.getType().getBaseClass())) healthValues.spawned(packet.getId());
    }

    public static void onHealthUpdate(Minecraft client, ClientboundSetEntityDataPacket packet) {
        syncWorld(client.level);
        healthValues.update(packet);
    }

    private static void refresh(Minecraft client) {
        syncWorld(client.level);

        if (!DragonTimerConfig.get().enabled || !DragonTimerConfig.get().dragonHealth
                || client.level == null
                || !DragonTimers.inDragonArena(client)) {
            labels = List.of();
            displaying = false;
            return;
        }

        // Recover dragons that were already loaded when this setting or the
        // arena detection became active. Subsequent updates use entity events.
        if (!displaying) {
            tracked.clear();
            for (var entity : client.level.entitiesForRendering()) {
                if (entity instanceof EnderDragon dragon) trackLoaded(dragon);
            }
            displaying = true;
        }

        List<HealthLabel> updated = new ArrayList<>();

        for (EnderDragon entity : tracked.values()) {
            if (entity.isRemoved() || !entity.isAlive()) continue;
            float health = healthValues.get(entity.getId());
            if (!Float.isFinite(health) || health <= 0) continue;

            updated.add(new HealthLabel(
                    entity,
                    formatHealth(health),
                    healthColor(health)
            ));
        }

        labels = List.copyOf(updated);
    }

    private static void renderWorld(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (!DragonTimerConfig.get().enabled || !DragonTimerConfig.get().dragonHealth
            || client.level == null || client.level != trackedLevel || client.player == null
            || MinecraftGuiAccess.hudHidden(client)) return;
        List<HealthLabel> current = labels;
        if (current.isEmpty()) return;

        var camera = context.levelState().cameraRenderState;
        if (camera == null || !camera.initialized) return;

        var pose = context.poseStack();
        Font font = client.font;
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);

        for (HealthLabel label : current) {
            if (label.entity().isRemoved() || !label.entity().isAlive()) continue;
            var position = label.entity().getPosition(partialTick);
            pose.pushPose();

            pose.translate(
                    position.x - camera.pos.x,
                    position.y - 1 - camera.pos.y,
                    position.z - camera.pos.z
            );

            pose.mulPose(
                    new Matrix4f().rotation(camera.orientation)
            );

            // Noamm's world text scale: 6 * 0.025.
            pose.scale(0.15f, -0.15f, 0.15f);

            context.submitNodeCollector().submitText(
                    pose,
                    -font.width(label.text()) / 2f,
                    0,
                    Component.literal(label.text()).getVisualOrderText(),
                    true,
                    Font.DisplayMode.SEE_THROUGH,
                    0xF000F0,
                    label.color(),
                    0,
                    0
            );

            pose.popPose();
        }
    }

    public static String formatHealth(float health) {
        if (health >= 1_000_000_000f) {
            float billions = health / 1_000_000_000f;

            if (billions == 1f) {
                return "1b";
            }

            return String.format(
                    Locale.ROOT,
                    "%.1fb",
                    billions
            );
        }

        if (health >= 1_000_000f) {
            return (int) (health / 1_000_000f) + "m";
        }

        if (health >= 1_000f) {
            return (int) (health / 1_000f) + "k";
        }

        return Integer.toString((int) health);
    }

    public static int healthColor(float health) {
        if (health >= 750_000_000f) {
            return 0xFF55FF55;
        }

        if (health >= 500_000_000f) {
            return 0xFFFFFF55;
        }

        if (health >= 250_000_000f) {
            return 0xFFFFAA00;
        }

        return 0xFFFF5555;
    }
}
