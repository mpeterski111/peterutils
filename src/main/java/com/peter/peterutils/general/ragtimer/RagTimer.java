package com.peter.peterutils.general.ragtimer;

import com.carnage.modernui.core.GuiModule;
import com.carnage.modernui.core.GuiSetting;
import com.peter.peterutils.CpsColorPickerScreen;
import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.MinecraftVersionCompat;
import com.peter.peterutils.PeterUtilsHudScreen;
import com.peter.peterutils.general.input.ToggleKey;
import com.peter.peterutils.general.notifications.ToggleNotifications;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.scores.DisplaySlot;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public final class RagTimer {
    private static final RagTimerState STATE = new RagTimerState(System::nanoTime);
    private static ClientLevel level;

    private static final class CastSounds {
        static final Set<Identifier> IDS = SoundEvents.WOLF_SOUNDS.values().stream()
            .map(variant -> variant.adultSounds().deathSound().value().location()).collect(Collectors.toUnmodifiableSet());
    }

    private RagTimer() { }

    public static void register() {
        var key = new ToggleKey();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            syncLevel(client);
            var config = RagTimerConfig.get();
            boolean down = config.toggleKeyCode != -1 && MinecraftVersionCompat.isKeyDown(client, config.toggleKeyCode);
            if (key.update(down, client.isWindowActive() && MinecraftGuiAccess.screen(client) == null)) {
                setEnabled(!config.enabled);
                if (client.player != null) ToggleNotifications.toggle("Rag Timer", config.enabled);
            }
            if (client.player == null || client.player.isDeadOrDying() || (!config.enabled && !STATE.isPreview())) {
                STATE.clear();
                return;
            }
            STATE.tick();
            if (STATE.pending() && !holdingRag(client)) STATE.swapped();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { STATE.clear(); level = null; });
    }

    private static void syncLevel(Minecraft client) {
        if (client.level != level) { STATE.clear(); level = client.level; }
    }

    private static boolean skyblock(Minecraft client) {
        if (client.level == null || client.player == null || client.player.isDeadOrDying()) return false;
        var sidebar = client.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
        return sidebar != null && RagCues.plain(sidebar.getDisplayName().getString()).toUpperCase(Locale.ROOT).contains("SKYBLOCK");
    }

    private static boolean holdingRag(Minecraft client) {
        if (client.player == null) return false;
        var data = client.player.getMainHandItem().get(DataComponents.CUSTOM_DATA);
        return data != null && RagCues.item(data.copyTag());
    }

    /** An input attempt arms detection silently; it cannot claim an active buff. */
    public static void onUse() {
        var client = Minecraft.getInstance();
        if (!RagTimerConfig.get().enabled || !client.isWindowActive() || MinecraftGuiAccess.screen(client) != null
            || !skyblock(client) || client.player.isSpectator() || !holdingRag(client)) return;
        syncLevel(client);
        STATE.arm();
    }

    public static void onGamePacket(Minecraft client, Packet<?> packet) {
        if (!(packet instanceof ClientboundSystemChatPacket) && !(packet instanceof ClientboundSoundPacket)
            && !(packet instanceof ClientboundSoundEntityPacket)) return;
        if (!RagTimerConfig.get().enabled) return;
        syncLevel(client);
        STATE.tick();
        if (!STATE.pending() || !skyblock(client)) return;
        if (packet instanceof ClientboundSystemChatPacket chat) {
            String text = chat.content().getString();
            if (RagCues.cancelled(text) || RagCues.failed(text)) STATE.cancel();
            else if (RagCues.used(text, chat.overlay())) STATE.acknowledge();
        } else if (packet instanceof ClientboundSoundPacket sound) {
            double dx = sound.getX() - client.player.getX(), dy = sound.getY() - client.player.getY(), dz = sound.getZ() - client.player.getZ();
            if (castSound(sound.getSound().value().location(), sound.getPitch(), dx * dx + dy * dy + dz * dz)) STATE.confirm();
        } else if (packet instanceof ClientboundSoundEntityPacket sound && sound.getId() == client.player.getId()) {
            if (castSound(sound.getSound().value().location(), sound.getPitch(), 0)) STATE.confirm();
        }
    }

    static boolean castSound(Identifier sound, float pitch, double distanceSquared) {
        return RagCues.castSound(CastSounds.IDS.contains(sound), pitch, distanceSquared);
    }

    public static void setEnabled(boolean enabled) {
        RagTimerConfig.get().enabled = enabled;
        RagTimerConfig.get().save();
        STATE.clear();
    }

    private static void preview() {
        var client = Minecraft.getInstance();
        if (client.player == null || client.level == null) return;
        syncLevel(client);
        STATE.preview();
        MinecraftGuiAccess.setScreen(client, null);
    }

    public static void render(GuiGraphicsExtractor graphics, Minecraft client) {
        syncLevel(client);
        var config = RagTimerConfig.get();
        if ((!config.enabled && !STATE.isPreview()) || client.player == null || client.level == null || client.player.isDeadOrDying()
            || MinecraftGuiAccess.hudHidden(client) || MinecraftGuiAccess.screen(client) instanceof PeterUtilsHudScreen) return;
        String text = STATE.text(config.showLabel, config.showChannel, config.milliseconds);
        if (text == null) return;
        float scale = (float) Math.min(config.scale, Math.max(1, graphics.guiWidth() - 16) / (double) Math.max(1, client.font.width(text)));
        float halfHeight = client.font.lineHeight * scale / 2;
        float y = (float) Math.clamp(graphics.guiHeight() * config.verticalPercent / 100, halfHeight, Math.max(halfHeight, graphics.guiHeight() - halfHeight));
        graphics.pose().pushMatrix();
        graphics.pose().translate(graphics.guiWidth() / 2f, y);
        graphics.pose().scale(scale, scale);
        graphics.text(client.font, text, -client.font.width(text) / 2, -client.font.lineHeight / 2,
            0xFF000000 | (STATE.buff() ? config.buffRgb : config.channelRgb), true);
        graphics.pose().popMatrix();
    }

    public static GuiModule module(Screen parent) {
        var config = RagTimerConfig.get();
        var module = new GuiModule("rag-timer", "Rag Timer", "Shows Ragnarock's remaining channel and strength buff time.",
            "General", false, () -> config.enabled, RagTimer::setEnabled);
        module.add(new GuiSetting.Toggle("channel", "Show channel", () -> config.showChannel,
            value -> { config.showChannel = value; config.save(); })
            .description("Shows the 3-second channel when the server acknowledges the ability. The buff starts only after its cast cue."));
        module.add(new GuiSetting.Toggle("label", "Show label", () -> config.showLabel,
            value -> { config.showLabel = value; config.save(); }));
        module.add(new GuiSetting.Toggle("milliseconds", "Milliseconds", () -> config.milliseconds,
            value -> { config.milliseconds = value; config.save(); })
            .description("Displays the remaining time in milliseconds, for example 9321ms."));
        module.add(new GuiSetting.Number("scale", "Title size", 0.5, 4, false, "x", () -> config.scale,
            value -> { config.scale = value; config.save(); }));
        module.add(new GuiSetting.Number("position", "Vertical position", 0, 100, true, "%", () -> config.verticalPercent,
            value -> { config.verticalPercent = value; config.save(); }));
        module.add(new GuiSetting.Color("buff-color", "Buff color", () -> 0xFF000000 | config.buffRgb,
            value -> { config.buffRgb = value & 0xFFFFFF; config.save(); })
            .withPicker(() -> MinecraftGuiAccess.setScreen(Minecraft.getInstance(), new CpsColorPickerScreen(parent,
                "Rag Buff Color", () -> config.buffRgb, value -> config.buffRgb = value & 0xFFFFFF, config::save))));
        module.add(new GuiSetting.Color("channel-color", "Channel color", () -> 0xFF000000 | config.channelRgb,
            value -> { config.channelRgb = value & 0xFFFFFF; config.save(); })
            .withPicker(() -> MinecraftGuiAccess.setScreen(Minecraft.getInstance(), new CpsColorPickerScreen(parent,
                "Rag Channel Color", () -> config.channelRgb, value -> config.channelRgb = value & 0xFFFFFF, config::save)))
            .visibleWhen(() -> config.showChannel));
        module.add(new GuiSetting.Action("preview", "Preview title", RagTimer::preview));
        module.add(new GuiSetting.Keybind("keybind", "Keybind", () -> config.toggleKeyCode == -1 ? 0 : config.toggleKeyCode,
            value -> { config.toggleKeyCode = value == 0 ? -1 : value; config.save(); }));
        return module;
    }
}
