package com.peter.peterutils.slayer.sven;

import com.carnage.modernui.core.GuiModule;
import com.carnage.modernui.core.GuiSetting;
import com.peter.peterutils.CpsColorPickerScreen;
import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.MinecraftVersionCompat;
import com.peter.peterutils.dungeons.starmob.StarMobBoxes;
import com.peter.peterutils.dungeons.starmob.StarMobRenderTypes;
import com.peter.peterutils.general.input.ToggleKey;
import com.peter.peterutils.general.notifications.ToggleNotifications;
import com.peter.peterutils.slayer.SlayerHighlightStyle;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.scores.DisplaySlot;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Selects an owned T5 boss or its possessed chief; never sends an attack. */
public final class SvenHelper {
    private record ChiefBody(Wolf wolf, SvenNames.Chief type) { }
    private static final SvenTargetTracker TRACKER = new SvenTargetTracker();
    private static final Map<Integer, ChiefBody> chiefs = new HashMap<>();
    private static final Map<Integer, Integer> chiefTags = new HashMap<>();
    private static ClientLevel level;
    private static Wolf boss;
    private static ArmorStand bossTag;
    private static int scanTick;

    private SvenHelper() { }

    public static void register() {
        ToggleKey key = new ToggleKey();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            var config = SvenConfig.get();
            boolean down = config.toggleKeyCode != -1 && MinecraftVersionCompat.isKeyDown(client, config.toggleKeyCode);
            if (key.update(down, client.isWindowActive() && MinecraftGuiAccess.screen(client) == null)) {
                setEnabled(!config.enabled);
                if (client.player != null) ToggleNotifications.toggle("Sven Helper", config.enabled);
            }
            tick(client);
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(SvenHelper::render);
    }

    public static void setEnabled(boolean enabled) {
        SvenConfig.get().enabled = enabled;
        SvenConfig.get().save();
        reset();
    }

    private static void reset() {
        boss = null;
        bossTag = null;
        chiefs.clear();
        chiefTags.clear();
        TRACKER.clear();
        scanTick = 0;
    }

    private static boolean active(Minecraft client) {
        if (!SvenConfig.get().enabled || client.level == null || client.player == null) return false;
        var sidebar = client.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
        return sidebar != null && SvenNames.clean(sidebar.getDisplayName().getString()).toUpperCase(Locale.ROOT).contains("SKYBLOCK");
    }

    private static void tick(Minecraft client) {
        if (client.level != level) { reset(); level = client.level; }
        if (!active(client)) { reset(); return; }
        if (boss != null && (boss.isRemoved() || !boss.isAlive() || boss.distanceToSqr(client.player) > 64 * 64)) reset();
        if (scanTick++ % 4 == 0) discover(client);
        if (boss == null) { TRACKER.clear(); return; }
        var observations = new ArrayList<SvenTargetTracker.Chief>();
        for (ChiefBody chief : chiefs.values()) {
            Wolf wolf = chief.wolf;
            if (wolf.isRemoved() || !wolf.isAlive() || wolf.distanceToSqr(boss) > 32 * 32) continue;
            observations.add(new SvenTargetTracker.Chief(wolf.getId(), chief.type, point(wolf.getX(), wolf.getY(), wolf.getZ()),
                wolf.getHealth() <= 1));
        }
        var anchor = bossTag != null && !bossTag.isRemoved() ? bossTag : boss;
        TRACKER.update(boss.getId(), boss.isInvisible(), point(anchor.getX(), anchor.getY(), anchor.getZ()), observations);
    }

    private static SvenTargetTracker.Point point(double x, double y, double z) {
        return new SvenTargetTracker.Point(x, y, z);
    }

    private static void discover(Minecraft client) {
        var bounds = client.player.getBoundingBox().inflate(48);
        List<Wolf> wolves = client.level.getEntitiesOfClass(Wolf.class, bounds, wolf -> wolf.isAlive() && !wolf.isRemoved());
        List<ArmorStand> tags = client.level.getEntitiesOfClass(ArmorStand.class, bounds, tag -> tag.hasCustomName() && !tag.isRemoved());
        String me = client.player.getGameProfile().name();
        if (boss == null) {
            Wolf owned = null;
            ArmorStand ownedTag = null;
            for (ArmorStand tag : tags) {
                if (!SvenNames.boss(tag.getCustomName().getString())) continue;
                Wolf body = bodyOf(tag, wolves, -1);
                if (body == null || ownership(body, tags, me) != 1) continue;
                boolean chief = tags.stream().anyMatch(other -> tagOf(body, other)
                    && SvenNames.chief(other.getCustomName().getString()) != null);
                if (chief) continue; // The floating boss tag can sit over a pup during possession.
                if (owned != null && owned != body) return; // Ambiguous ownership: wait for the next metadata update.
                owned = body;
                ownedTag = tag;
            }
            boss = owned;
            bossTag = ownedTag;
        }
        if (boss == null) return;
        Map<Integer, ChiefBody> found = new HashMap<>();
        for (ArmorStand tag : tags) {
            SvenNames.Chief type = SvenNames.chief(tag.getCustomName().getString());
            if (type == null) continue;
            Wolf body = bodyOf(tag, wolves, boss.getId());
            if (body == null || body == boss || body.distanceToSqr(boss) > 32 * 32 || ownership(body, tags, me) != 1) continue;
            found.put(body.getId(), new ChiefBody(body, type));
        }
        // Keep already associated bodies through temporary tag overlap or missing
        // metadata. Their live entity identity remains valid until they leave.
        chiefs.entrySet().removeIf(entry -> entry.getValue().wolf.isRemoved()
            || !entry.getValue().wolf.isAlive() || entry.getValue().wolf.distanceToSqr(boss) > 32 * 32);
        chiefs.putAll(found);
        chiefTags.clear();
        for (ArmorStand tag : tags) {
            if (tag == bossTag) continue;
            String text = tag.getCustomName().getString();
            if (SvenNames.chief(text) == null && SvenNames.owner(text, me) == 0
                && !SvenNames.clean(text).strip().equals("SLAYER BOSS")) continue;
            int attached = -1;
            for (ChiefBody chief : chiefs.values()) {
                if (!tagOf(chief.wolf, tag)) continue;
                if (attached != -1) { attached = -1; break; }
                attached = chief.wolf.getId();
            }
            if (attached != -1) chiefTags.put(tag.getId(), attached);
        }
    }

    /** Rendering only: hidden wolves remain in the world and can still be tracked. */
    public static boolean hideEntity(Entity entity) {
        var config = SvenConfig.get();
        if (!config.enabled || !config.hideUnpossessed || boss == null || boss.isRemoved() || !boss.isAlive()
            || entity == boss || Minecraft.getInstance().level != level) return false;
        int chief = entity instanceof Wolf ? entity.getId() : chiefTags.getOrDefault(entity.getId(), -1);
        if (!chiefs.containsKey(chief) || !active(Minecraft.getInstance())) return false;
        var wolf = chiefs.get(chief).wolf;
        if (wolf.isRemoved() || !wolf.isAlive() || wolf.distanceToSqr(boss) > 32 * 32) return false;
        int selected = TRACKER.target();
        if (boss.isInvisible() && !chiefs.containsKey(selected)) return false;
        return SvenVisibility.hide(boss.isInvisible(), selected, chief);
    }

    private static boolean tagOf(Wolf wolf, ArmorStand tag) {
        double dx = wolf.getX() - tag.getX(), dz = wolf.getZ() - tag.getZ(), dy = tag.getY() - wolf.getY();
        return dx * dx + dz * dz < 0.9 * 0.9 && dy > 0.15 && dy < 4;
    }

    private static int ownership(Wolf wolf, List<ArmorStand> tags, String player) {
        int result = 0;
        for (ArmorStand tag : tags) {
            if (!tagOf(wolf, tag)) continue;
            int owner = SvenNames.owner(tag.getCustomName().getString(), player);
            if (owner < 0) return -1;
            if (owner > 0) result = 1;
        }
        return result;
    }

    private static Wolf bodyOf(ArmorStand tag, List<Wolf> wolves, int excludedId) {
        var bodies = wolves.stream().map(wolf -> new SvenTagAssociation.Body(wolf.getId(),
            point(wolf.getX(), wolf.getY(), wolf.getZ()))).toList();
        int selected = SvenTagAssociation.body(point(tag.getX(), tag.getY(), tag.getZ()), bodies, excludedId);
        return wolves.stream().filter(wolf -> wolf.getId() == selected).findFirst().orElse(null);
    }

    /** Called by the existing packet processor on the client thread, including bundled packets. */
    public static void onGamePacket(Minecraft client, Packet<?> packet) {
        if (!(packet instanceof ClientboundLevelParticlesPacket particles) || !active(client)
            || level != client.level || boss == null || boss.isRemoved() || !boss.isInvisible()) return;
        var cue = SvenParticleCue.read(particles);
        if (cue != null) TRACKER.soul(cue);
    }

    private static void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (!active(client) || client.level != level || boss == null || boss.isRemoved() || MinecraftGuiAccess.hudHidden(client)) return;
        var camera = context.levelState().cameraRenderState;
        if (camera == null || !camera.initialized) return;
        int selected = TRACKER.target();
        Wolf target = selected == boss.getId() ? boss : chiefs.containsKey(selected) ? chiefs.get(selected).wolf : null;
        if (target != null && (target.isRemoved() || !target.isAlive() || (target != boss && target.getHealth() <= 1))) return;
        var config = SvenConfig.get();
        int color = 0xFF000000 | config.colorRgb;
        var pose = context.poseStack();
        float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        if (target != null && config.outline) {
            var style = SlayerHighlightStyle.from(config.highlightStyle);
            var box = target.getBoundingBox().move(target.getPosition(partial).subtract(target.position())).inflate(config.outlinePadding)
                .move(-camera.pos.x, -camera.pos.y, -camera.pos.z);
            if (style.filled && config.fillOpacity > 0) {
                int fill = SlayerHighlightStyle.fillColor(config.colorRgb, config.fillOpacity);
                context.submitNodeCollector().submitCustomGeometry(pose, StarMobRenderTypes.FILLED,
                    (matrix, vertices) -> StarMobBoxes.fill(matrix, vertices, box, fill));
            }
            if (style.outline) {
                context.submitNodeCollector().submitCustomGeometry(pose, StarMobRenderTypes.OUTLINE,
                    (matrix, vertices) -> StarMobBoxes.outline(matrix, vertices, box, 0xFF000000, (float) config.lineWidth + 2));
                context.submitNodeCollector().submitCustomGeometry(pose, StarMobRenderTypes.OUTLINE,
                    (matrix, vertices) -> StarMobBoxes.outline(matrix, vertices, box, color, (float) config.lineWidth));
            }
        }
        if (!config.label) return;
        var labelEntity = target != null ? target : bossTag != null && !bossTag.isRemoved() ? bossTag : boss;
        String text = target == null ? "Finding possessed wolf..." : target == boss ? "Hit: Packmaster Soul"
            : "Hit: " + chiefs.get(selected).type.label + " Wolf";
        var position = labelEntity.getPosition(partial);
        pose.pushPose();
        pose.translate(position.x - camera.pos.x, position.y + labelEntity.getBbHeight() + 0.65 - camera.pos.y, position.z - camera.pos.z);
        pose.mulPose(new Matrix4f().rotation(camera.orientation));
        pose.scale(0.025f, -0.025f, 0.025f);
        context.submitNodeCollector().submitText(pose, -client.font.width(text) / 2f, 0,
            Component.literal(text).getVisualOrderText(), true, Font.DisplayMode.SEE_THROUGH, 0xF000F0,
            target == null ? 0xFFFFCC55 : color, 0, 0);
        pose.popPose();
    }

    public static GuiModule module(Screen parent) {
        var config = SvenConfig.get();
        var module = new GuiModule("sven-helper", "Sven Helper", "Marks your Packmaster Soul's possessed wolf using its name tag and soul particles.",
            "Slayer", false, () -> config.enabled, SvenHelper::setEnabled);
        module.add(new GuiSetting.Toggle("outline", "Target highlight", () -> config.outline,
            value -> { config.outline = value; config.save(); }));
        module.add(new GuiSetting.Mode("style", "Highlight style", SlayerHighlightStyle.LABELS, () -> config.highlightStyle,
            value -> { config.highlightStyle = value; config.save(); }).visibleWhen(() -> config.outline));
        module.add(new GuiSetting.Number("opacity", "Fill opacity", 0, 100, true, "%", () -> config.fillOpacity,
            value -> { config.fillOpacity = value; config.save(); })
            .visibleWhen(() -> config.outline && SlayerHighlightStyle.from(config.highlightStyle).filled));
        module.add(new GuiSetting.Toggle("label", "Target label", () -> config.label,
            value -> { config.label = value; config.save(); }));
        module.add(new GuiSetting.Toggle("hide-unpossessed", "Hide unpossessed wolves", () -> config.hideUnpossessed,
            value -> { config.hideUnpossessed = value; config.save(); }));
        module.add(new GuiSetting.Number("width", "Outline width", 1, 10, false, "", () -> config.lineWidth,
            value -> { config.lineWidth = value; config.save(); })
            .visibleWhen(() -> config.outline && SlayerHighlightStyle.from(config.highlightStyle).outline));
        module.add(new GuiSetting.Number("padding", "Box padding", 0.04, 0.5, false, " blocks", () -> config.outlinePadding,
            value -> { config.outlinePadding = value; config.save(); }).visibleWhen(() -> config.outline));
        module.add(new GuiSetting.Color("color", "Target color", () -> 0xFF000000 | config.colorRgb,
            color -> { config.colorRgb = color & 0xFFFFFF; config.save(); })
            .withPicker(() -> MinecraftGuiAccess.setScreen(Minecraft.getInstance(), new CpsColorPickerScreen(parent,
                "Sven Target Color", () -> config.colorRgb, color -> config.colorRgb = color & 0xFFFFFF, config::save))));
        module.add(new GuiSetting.Keybind("keybind", "Keybind", () -> config.toggleKeyCode == -1 ? 0 : config.toggleKeyCode,
            value -> { config.toggleKeyCode = value == 0 ? -1 : value; config.save(); }));
        return module;
    }
}
