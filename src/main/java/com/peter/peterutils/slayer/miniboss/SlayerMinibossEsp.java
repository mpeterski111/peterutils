package com.peter.peterutils.slayer.miniboss;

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
import com.peter.peterutils.slayer.sven.SvenHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.DisplaySlot;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SlayerMinibossEsp {
    private static ClientLevel level;
    private static List<LivingEntity> targets = List.of();
    private static int scanTick;

    private SlayerMinibossEsp() { }

    public static void register() {
        var key = new ToggleKey();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            var config = MinibossConfig.get();
            boolean down = config.toggleKeyCode != -1 && MinecraftVersionCompat.isKeyDown(client, config.toggleKeyCode);
            if (key.update(down, client.isWindowActive() && MinecraftGuiAccess.screen(client) == null)) {
                setEnabled(!config.enabled);
                if (client.player != null) ToggleNotifications.toggle("Slayer Miniboss ESP", config.enabled);
            }
            tick(client);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());
        LevelRenderEvents.COLLECT_SUBMITS.register(SlayerMinibossEsp::render);
    }

    public static void setEnabled(boolean enabled) {
        MinibossConfig.get().enabled = enabled;
        MinibossConfig.get().save();
        reset();
    }

    private static void reset() { targets = List.of(); level = null; scanTick = 0; }

    private static boolean active(Minecraft client) {
        if (!MinibossConfig.get().enabled || client.player == null || client.level == null) return false;
        var sidebar = client.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
        return sidebar != null && MinibossNames.skyblock(sidebar.getDisplayName().getString());
    }

    private static boolean body(LivingEntity entity) {
        return !(entity instanceof ArmorStand) && !(entity instanceof Player) && entity.isAlive() && !entity.isRemoved();
    }

    private static boolean family(LivingEntity body, MinibossNames.Family family) {
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(body.getType()).getPath();
        return switch (family) {
            case ZOMBIE -> type.equals("zombie") || type.equals("zombie_villager") || type.equals("husk");
            case SPIDER -> type.equals("spider") || type.equals("cave_spider");
            case WOLF -> type.equals("wolf");
            case ENDERMAN -> type.equals("enderman");
            case BLAZE -> type.equals("blaze");
            case UNKNOWN -> true;
        };
    }

    private static void tick(Minecraft client) {
        if (client.level != level) { reset(); level = client.level; }
        if (!active(client)) { targets = List.of(); scanTick = 0; return; }
        if (scanTick++ % 5 != 0) return;
        double range = MinibossConfig.get().range;
        var nearby = client.level.getEntitiesOfClass(LivingEntity.class, client.player.getBoundingBox().inflate(range),
            entity -> !entity.isRemoved() && entity.isAlive());
        var bodies = nearby.stream().filter(SlayerMinibossEsp::body).toList();
        Map<Integer, LivingEntity> found = new HashMap<>();
        for (LivingEntity tag : nearby) {
            if (!tag.hasCustomName()) continue;
            var kind = MinibossNames.classify(tag.getCustomName().getString());
            if (kind == null) continue;
            if (body(tag) && family(tag, kind)) { found.put(tag.getId(), tag); continue; }
            if (!(tag instanceof ArmorStand)) continue;
            var candidates = bodies.stream().filter(entity -> family(entity, kind))
                .map(entity -> new MinibossAssociation.Body(entity.getId(), entity.getX(), entity.getY(), entity.getZ(), entity.getBbHeight())).toList();
            int id = MinibossAssociation.body(tag.getX(), tag.getY(), tag.getZ(), candidates);
            bodies.stream().filter(entity -> entity.getId() == id).findFirst().ifPresent(entity -> found.put(id, entity));
        }
        targets = List.copyOf(found.values());
    }

    private static void render(LevelRenderContext context) {
        var client = Minecraft.getInstance();
        if (!active(client) || client.level != level || MinecraftGuiAccess.hudHidden(client)) return;
        var camera = context.levelState().cameraRenderState;
        if (camera == null || !camera.initialized) return;
        var config = MinibossConfig.get();
        var style = SlayerHighlightStyle.from(config.style);
        float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for (var entity : targets) {
            if (!body(entity) || entity.distanceToSqr(client.player) > config.range * config.range || SvenHelper.hideEntity(entity)) continue;
            var box = entity.getBoundingBox().move(entity.getPosition(partial).subtract(entity.position())).inflate(config.boxPadding)
                .move(-camera.pos.x, -camera.pos.y, -camera.pos.z);
            if (style.filled && config.fillOpacity > 0) {
                int color = SlayerHighlightStyle.fillColor(config.colorRgb, config.fillOpacity);
                context.submitNodeCollector().submitCustomGeometry(context.poseStack(), StarMobRenderTypes.FILLED,
                    (matrix, vertices) -> StarMobBoxes.fill(matrix, vertices, box, color));
            }
            if (style.outline) context.submitNodeCollector().submitCustomGeometry(context.poseStack(), StarMobRenderTypes.OUTLINE,
                (matrix, vertices) -> StarMobBoxes.outline(matrix, vertices, box, 0xFF000000 | config.colorRgb, (float) config.lineWidth));
        }
    }

    public static GuiModule module(Screen parent) {
        var config = MinibossConfig.get();
        var module = new GuiModule("slayer-miniboss-esp", "Slayer Miniboss ESP", "Highlights nearby slayer minibosses through walls.",
            "Slayer", false, () -> config.enabled, SlayerMinibossEsp::setEnabled);
        module.add(new GuiSetting.Mode("style", "Style", SlayerHighlightStyle.LABELS, () -> config.style,
            value -> { config.style = value; config.save(); }));
        module.add(new GuiSetting.Color("color", "Color", () -> 0xFF000000 | config.colorRgb,
            color -> { config.colorRgb = color & 0xFFFFFF; config.save(); })
            .withPicker(() -> MinecraftGuiAccess.setScreen(Minecraft.getInstance(), new CpsColorPickerScreen(parent,
                "Slayer Miniboss Color", () -> config.colorRgb, color -> config.colorRgb = color & 0xFFFFFF, config::save))));
        module.add(new GuiSetting.Number("opacity", "Fill opacity", 0, 100, true, "%", () -> config.fillOpacity,
            value -> { config.fillOpacity = value; config.save(); }).visibleWhen(() -> SlayerHighlightStyle.from(config.style).filled));
        module.add(new GuiSetting.Number("width", "Outline width", 1, 10, false, "", () -> config.lineWidth,
            value -> { config.lineWidth = value; config.save(); }).visibleWhen(() -> SlayerHighlightStyle.from(config.style).outline));
        module.add(new GuiSetting.Number("range", "Range", 16, 128, true, " blocks", () -> config.range,
            value -> { config.range = value; config.save(); }));
        module.add(new GuiSetting.Number("padding", "Box padding", 0.04, 0.5, false, " blocks", () -> config.boxPadding,
            value -> { config.boxPadding = value; config.save(); }));
        module.add(new GuiSetting.Keybind("keybind", "Keybind", () -> config.toggleKeyCode == -1 ? 0 : config.toggleKeyCode,
            value -> { config.toggleKeyCode = value == 0 ? -1 : value; config.save(); }));
        return module;
    }
}
