package com.peter.peterutils.slayer.bossspawn;

import com.carnage.modernui.core.GuiModule;
import com.carnage.modernui.core.GuiSetting;
import com.peter.peterutils.CpsColorPickerScreen;
import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsHudScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.scores.DisplaySlot;

import java.util.Locale;

public final class SlayerBossSpawned {
    private static final SlayerSpawnState BOSS = new SlayerSpawnState(SlayerSpawnState.Kind.BOSS, System::nanoTime);
    private static final SlayerSpawnState MINI = new SlayerSpawnState(SlayerSpawnState.Kind.MINIBOSS, System::nanoTime);
    private static ClientLevel level;

    private SlayerBossSpawned() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            syncLevel(client);
            if (client.player == null || client.player.isDeadOrDying()) { clear(); return; }
            for (var kind : SlayerSpawnState.Kind.values()) {
                var config = SlayerSpawnConfig.get().alert(kind);
                var state = state(kind);
                if ((!config.enabled || !config.showTitle) && !state.isPreview()) state.clear();
                state.visible();
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { clear(); level = null; });
    }

    private static SlayerSpawnState state(SlayerSpawnState.Kind kind) { return kind == SlayerSpawnState.Kind.BOSS ? BOSS : MINI; }
    private static void clear() { BOSS.clear(); MINI.clear(); }
    private static void dismissOther(SlayerSpawnState.Kind kind) { (kind == SlayerSpawnState.Kind.BOSS ? MINI : BOSS).dismiss(); }

    private static void syncLevel(Minecraft client) {
        if (client.level != level) { clear(); level = client.level; }
    }

    /** Called only for the server's non-actionbar system messages, before chat filters. */
    public static void onServerMessage(Minecraft client, String message) {
        if (!client.isSameThread() || client.level == null
            || client.player == null || client.player.isDeadOrDying()) return;
        var sidebar = client.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
        if (sidebar == null || !SlayerSpawnState.plain(sidebar.getDisplayName().getString()).toUpperCase(Locale.ROOT).contains("SKYBLOCK")) return;
        syncLevel(client);
        for (var kind : SlayerSpawnState.Kind.values()) {
            var config = SlayerSpawnConfig.get().alert(kind);
            if (config.enabled && config.showTitle && state(kind).receive(message, config.duration)) dismissOther(kind);
        }
    }

    private static void setEnabled(SlayerSpawnState.Kind kind, boolean enabled) {
        SlayerSpawnConfig.get().alert(kind).enabled = enabled;
        SlayerSpawnConfig.get().save();
        state(kind).clear();
    }

    private static void preview(SlayerSpawnState.Kind kind) {
        var client = Minecraft.getInstance();
        if (client.player == null || client.level == null) return;
        syncLevel(client);
        state(kind).preview(SlayerSpawnConfig.get().alert(kind).duration);
        dismissOther(kind);
        MinecraftGuiAccess.setScreen(client, null);
    }

    public static void render(GuiGraphicsExtractor graphics, Minecraft client) {
        syncLevel(client);
        if (client.player == null || client.level == null || client.player.isDeadOrDying()
            || MinecraftGuiAccess.hudHidden(client) || MinecraftGuiAccess.screen(client) instanceof PeterUtilsHudScreen) return;
        for (var kind : SlayerSpawnState.Kind.values()) {
            var config = SlayerSpawnConfig.get().alert(kind);
            var state = state(kind);
            if (state.visible() && ((config.enabled && config.showTitle) || state.isPreview())) draw(graphics, client, kind.title, config);
        }
    }

    private static void draw(GuiGraphicsExtractor graphics, Minecraft client, String title, SlayerSpawnConfig.Alert config) {
        float scale = (float) Math.min(config.scale, Math.max(1, graphics.guiWidth() - 16) / (double) Math.max(1, client.font.width(title)));
        graphics.pose().pushMatrix();
        graphics.pose().translate(graphics.guiWidth() / 2f, graphics.guiHeight() / 2f);
        graphics.pose().scale(scale, scale);
        graphics.text(client.font, title, -client.font.width(title) / 2, -client.font.lineHeight / 2,
            0xFF000000 | config.textRgb, true);
        graphics.pose().popMatrix();
    }

    public static GuiModule module(Screen parent) {
        return module(parent, SlayerSpawnState.Kind.BOSS);
    }

    public static GuiModule minibossModule(Screen parent) {
        return module(parent, SlayerSpawnState.Kind.MINIBOSS);
    }

    private static GuiModule module(Screen parent, SlayerSpawnState.Kind kind) {
        var config = SlayerSpawnConfig.get().alert(kind);
        boolean miniboss = kind == SlayerSpawnState.Kind.MINIBOSS;
        String name = miniboss ? "Slayer Miniboss Spawned" : "Slayer Boss Spawned";
        var module = new GuiModule(miniboss ? "slayer-miniboss-spawned" : "slayer-boss-spawned", name,
            "Shows a title when your own slayer " + (miniboss ? "miniboss" : "boss") + " spawns.",
            "Slayer", false, () -> config.enabled, value -> setEnabled(kind, value));
        module.add(new GuiSetting.Toggle("show-title", "Show title", () -> config.showTitle,
            value -> { config.showTitle = value; SlayerSpawnConfig.get().save(); if (!value) state(kind).clear(); }));
        module.add(new GuiSetting.Number("scale", "Scale", 0.5, 4, false, "x", () -> config.scale,
            value -> { config.scale = value; SlayerSpawnConfig.get().save(); }));
        module.add(new GuiSetting.Color("color", "Color", () -> 0xFF000000 | config.textRgb,
            value -> { config.textRgb = value & 0xFFFFFF; SlayerSpawnConfig.get().save(); })
            .withPicker(() -> MinecraftGuiAccess.setScreen(Minecraft.getInstance(), new CpsColorPickerScreen(parent,
                name + " Color", () -> config.textRgb, value -> config.textRgb = value & 0xFFFFFF, SlayerSpawnConfig.get()::save))));
        module.add(new GuiSetting.Number("duration", "Duration", 0.5, 10, false, "s", () -> config.duration,
            value -> { config.duration = value; SlayerSpawnConfig.get().save(); }));
        module.add(new GuiSetting.Action("preview", "Preview title", () -> preview(kind)));
        return module;
    }
}
