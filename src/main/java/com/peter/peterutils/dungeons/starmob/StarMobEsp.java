package com.peter.peterutils.dungeons.starmob;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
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
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Blade's name-tag/body association, rendered as boxes without changing entity glow. */
public final class StarMobEsp {
    private record Target(LivingEntity entity, ArmorStand tag, StarMobNames.Kind kind) { }
    private record Box(AABB bounds, int rgb) { }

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
            targets = targets.stream().filter(target -> target.entity != entity && target.tag != entity).toList();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> syncLevel(null));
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
            LivingEntity living = body instanceof LivingEntity candidate && isBody(client, candidate)
                && StarMobLayout.tagFits(tag.position(), candidate.getBoundingBox()) ? candidate : null;
            if (living == null) {
                // Entity IDs can change when extra server holograms are inserted.
                var candidates = client.level.getEntitiesOfClass(LivingEntity.class,
                    tag.getBoundingBox().inflate(1.5, 4, 1.5), candidate -> isBody(client, candidate));
                int id = StarMobLayout.nearestBody(tag.position(), candidates.stream()
                    .map(candidate -> new StarMobLayout.Body(candidate.getId(), candidate.getBoundingBox())).toList());
                living = candidates.stream().filter(candidate -> candidate.getId() == id).findFirst().orElse(null);
            }
            if (living != null) found.put(living.getId(), new Target(living, tag, kind));
        }
        targets = found.values().stream().sorted(Comparator.comparingInt(target -> target.entity.getId())).toList();
    }

    private static boolean isBody(Minecraft client, LivingEntity body) {
        return !(body instanceof ArmorStand) && body.isAlive() && !body.isRemoved()
            && (!(body instanceof Player player) || (client.getConnection() != null
                && client.getConnection().getPlayerInfo(player.getUUID()) == null));
    }

    private static void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (!canRender(client) || client.level != level || MinecraftGuiAccess.hudHidden(client)) return;
        var camera = context.levelState().cameraRenderState;
        if (camera == null || !camera.initialized) return;
        StarMobConfig config = StarMobConfig.get();
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        boolean filled = "Filled".equals(config.style) || "Both".equals(config.style);
        boolean outline = !"Filled".equals(config.style);
        List<Box> frame = new ArrayList<>(targets.size());
        for (Target target : targets) {
            LivingEntity entity = target.entity;
            if (target.tag.isRemoved() || !isBody(client, entity) || (config.hideInvisible && entity.isInvisible())) continue;
            AABB box = StarMobLayout.box(entity.getBoundingBox(), entity.position(), entity.getPosition(partialTick), camera.pos);
            if (box == null || box.contains(0, 0, 0)) continue;
            frame.add(new Box(box, config.color(target.kind) & 0xFFFFFF));
        }
        if (frame.isEmpty()) return;
        frame.sort(Comparator.comparingDouble((Box box) -> box.bounds.getCenter().lengthSqr()).reversed());
        var snapshot = List.copyOf(frame);
        var pose = context.poseStack();
        int alpha = (int) Math.round(Math.clamp(config.fillOpacity, 0, 100) * 255.0 / 100) << 24;
        if (filled && alpha != 0) context.submitNodeCollector().submitCustomGeometry(pose, StarMobRenderTypes.FILLED,
            (matrix, vertices) -> {
                for (Box box : snapshot) StarMobBoxes.fillVisible(matrix, vertices, box.bounds, alpha | box.rgb);
            });
        if (!outline) return;
        float lineWidth = Math.clamp(config.lineWidth, 1, 6);
        boolean contrast = config.outlineContrast;
        context.submitNodeCollector().submitCustomGeometry(pose, StarMobRenderTypes.OUTLINE, (matrix, vertices) -> {
            if (contrast) for (Box box : snapshot)
                StarMobBoxes.outline(matrix, vertices, box.bounds, 0xB0000000, lineWidth + 2);
            for (Box box : snapshot)
                StarMobBoxes.outline(matrix, vertices, box.bounds, 0xFF000000 | box.rgb, lineWidth);
        });
    }
}
