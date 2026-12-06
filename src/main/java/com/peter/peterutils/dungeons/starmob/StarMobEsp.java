package com.peter.peterutils.dungeons.starmob;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Blade's name-tag/body association, rendered as boxes without changing entity glow. */
public final class StarMobEsp {
    private record Target(LivingEntity entity, StarMobNames.Kind kind) { }

    private static final Map<Integer, ArmorStand> tags = new HashMap<>();
    private static ClientLevel level;
    private static List<Target> targets = List.of();
    private static int tick;
    private static boolean active;

    private StarMobEsp() { }

    public static void register() {
        ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            syncLevel(world);
            if (entity instanceof ArmorStand stand) tags.put(stand.getId(), stand);
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (world != level) return;
            tags.remove(entity.getId());
            targets = targets.stream().filter(target -> target.entity != entity).toList();
        });
        ClientTickEvents.END_CLIENT_TICK.register(StarMobEsp::tick);
        LevelRenderEvents.COLLECT_SUBMITS.register(StarMobEsp::render);
    }

    public static void setEnabled(boolean enabled) {
        StarMobConfig.get().enabled = enabled;
        StarMobConfig.get().save();
        targets = List.of();
        active = false;
    }

    private static void syncLevel(ClientLevel world) {
        if (world == level) return;
        level = world;
        tags.clear();
        targets = List.of();
        tick = 0;
        active = false;
    }

    private static boolean canRender(Minecraft client) {
        return StarMobConfig.get().enabled && client.level != null && client.player != null
            && PeterUtilsClient.isInDungeon() && !client.player.hasEffect(MobEffects.BLINDNESS);
    }

    private static void tick(Minecraft client) {
        syncLevel(client.level);
        if (!canRender(client)) {
            targets = List.of();
            active = false;
            return;
        }
        // Retry after metadata arrives, without scanning the world's entity list each frame.
        if (active && tick++ % 5 != 0) return;
        active = true;
        Map<Integer, Target> found = new HashMap<>();
        for (ArmorStand tag : tags.values()) {
            if (tag.isRemoved()) continue;
            StarMobNames.Kind kind = StarMobNames.classify(tag.getCustomName());
            if (kind == null) continue;
            var body = client.level.getEntity(StarMobNames.bodyId(tag.getId(), tag.getCustomName().getString()));
            if (body instanceof LivingEntity living && !(body instanceof ArmorStand)
                && (!(body instanceof Player player) || client.getConnection() == null
                    || client.getConnection().getPlayerInfo(player.getUUID()) == null)
                && living.isAlive()) found.put(body.getId(), new Target(living, kind));
        }
        targets = new ArrayList<>(found.values());
    }

    private static void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (!canRender(client) || MinecraftGuiAccess.hudHidden(client)) return;
        var camera = context.levelState().cameraRenderState;
        if (camera == null || !camera.initialized) return;
        StarMobConfig config = StarMobConfig.get();
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        boolean filled = "Filled".equals(config.style) || "Both".equals(config.style);
        boolean outline = !"Filled".equals(config.style);
        for (Target target : targets) {
            LivingEntity entity = target.entity;
            if (entity.isRemoved() || !entity.isAlive() || (config.hideInvisible && entity.isInvisible())) continue;
            var position = entity.getPosition(partialTick);
            AABB box = entity.getDimensions(entity.getPose()).makeBoundingBox(position)
                .move(-camera.pos.x, -camera.pos.y, -camera.pos.z);
            int rgb = config.color(target.kind) & 0xFFFFFF;
            int fill = ((int) Math.round(config.fillOpacity * 2.55) << 24) | rgb;
            var pose = context.poseStack();
            if (filled) context.submitNodeCollector().submitCustomGeometry(pose, StarMobRenderTypes.FILLED,
                (matrix, vertices) -> StarMobBoxes.fill(matrix, vertices, box, fill));
            if (outline) {
                float lineWidth = (float) config.lineWidth;
                context.submitNodeCollector().submitCustomGeometry(pose, StarMobRenderTypes.OUTLINE,
                    (matrix, vertices) -> StarMobBoxes.outline(matrix, vertices, box, 0xFF000000 | rgb, lineWidth));
            }
        }
    }
}
