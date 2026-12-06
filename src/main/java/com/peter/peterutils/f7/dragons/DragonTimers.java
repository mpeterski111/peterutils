package com.peter.peterutils.f7.dragons;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsHudScreen;
import com.peter.peterutils.f7.dragons.DragonSpawnClock.Dragon;
import com.peter.peterutils.general.autoclicker.CpsHud;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Dragon timers and shared packet tracking adapted from NoammAddons. */
public final class DragonTimers {
    private static final DragonSpawnClock CLOCK = new DragonSpawnClock();
    private static final DragonArena ARENA = new DragonArena();
    private static ClientLevel level;
    private record WorldTimer(Dragon dragon, String text) { }
    private record Display(String hudText, int hudColor, List<WorldTimer> worldTimers) { }
    private static final Display EMPTY = new Display("", 0, List.of());
    private static volatile Display display = EMPTY;

    private DragonTimers() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            syncLevel(client);
            publish(client);
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(DragonTimers::renderWorld);
    }

    private static void syncLevel(Minecraft client) {
        if (client.level == level) return;
        level = client.level;
        CLOCK.reset();
        ARENA.reset();
        display = EMPTY;
    }

    static boolean inPhase(Minecraft client) {
        return client.player != null && ARENA.inPhase(client.player.getX(), client.player.getY(), client.player.getZ());
    }

    static boolean inDragonArena(Minecraft client) {
        if (client.player == null) return false;
        if (com.peter.peterutils.PeterUtilsClient.isMasterSeven(client)) ARENA.observeLocation("The Catacombs (M7)");
        return ARENA.inArena(client.player.getX(), client.player.getZ());
    }

    public static void onGamePacket(Minecraft client, Packet<?> packet) {
        syncLevel(client);

        // Preserve health and identity before the phase detector catches up,
        // including while the display is disabled. Never discard a spawn.
        if (packet instanceof ClientboundAddEntityPacket spawn) DragonHealth.onSpawn(client, spawn);
        else if (packet instanceof ClientboundSetEntityDataPacket data) DragonHealth.onHealthUpdate(client, data);

        if (packet instanceof ClientboundSetPlayerTeamPacket team) {
            team.getParameters().ifPresent(parameters ->
                    ARENA.observeLocation(DragonPacketTiming.teamText(parameters))
            );
        }

        if (!inPhase(client)) return;
        DragonTimerConfig config = DragonTimerConfig.get();
        if (!config.enabled) return;

        if (packet instanceof ClientboundLevelParticlesPacket particles) {
            if (config.enabled) DragonPacketTiming.cue(CLOCK, particles);
        } else if (packet instanceof ClientboundAddEntityPacket spawn) {
            if (EnderDragon.class.isAssignableFrom(spawn.getType().getBaseClass())) {
                if (config.enabled) CLOCK.spawned(spawn.getX(), spawn.getZ());
            }
        }

        publish(client);
    }

    public static void onServerTicks(Minecraft client, int ticks) {
        syncLevel(client);
        for (int i = 0; i < ticks; i++) CLOCK.tick();
        publish(client);
    }

    private static String format(int ticks) {
        DragonTimerConfig config = DragonTimerConfig.get();
        return config.timerStyle.format(ticks, config.timerSymbol);
    }

    private static void publish(Minecraft client) {
        DragonTimerConfig config = DragonTimerConfig.get();
        if (!config.enabled || !config.dragonTimer || !inPhase(client)) {
            display = EMPTY;
            return;
        }
        List<WorldTimer> worldTimers = new ArrayList<>();
        for (Dragon dragon : Dragon.values()) {
            int ticks = CLOCK.remaining(dragon);
            if (ticks > 0) worldTimers.add(new WorldTimer(dragon, dragon.label + ": " + format(ticks)));
        }
        Dragon priority = CLOCK.nextDragon();
        display = new Display(priority == null ? "" : format(CLOCK.remaining(priority)),
            priority == null ? 0 : priority.color, List.copyOf(worldTimers));
    }

    public static void render(GuiGraphicsExtractor graphics, Minecraft client) {
        Display current = display;
        if (current.hudText.isEmpty() || MinecraftGuiAccess.hudHidden(client)
            || MinecraftGuiAccess.screen(client) instanceof PeterUtilsHudScreen) return;
        draw(graphics, client.font, current.hudText, current.hudColor,
            hudX(graphics.guiWidth(), width(client.font, current.hudText)), hudY(graphics.guiHeight(), client.font));
    }

    private static void renderWorld(LevelRenderContext context) {
        Display current = display;
        if (current.worldTimers.isEmpty()) return;
        var camera = context.levelState().cameraRenderState;
        var pose = context.poseStack();
        Font font = Minecraft.getInstance().font;
        for (WorldTimer timer : current.worldTimers) {
            Dragon dragon = timer.dragon;
            pose.pushPose();
            pose.translate(dragon.spawnX - camera.pos.x, 14 - camera.pos.y, dragon.spawnZ - camera.pos.z);
            pose.mulPose(new org.joml.Matrix4f().rotation(camera.orientation));
            pose.scale(0.15f, -0.15f, 0.15f); // Noamm's world text scale: 6 * 0.025.
            context.submitNodeCollector().submitText(pose, -font.width(timer.text) / 2f, 0,
                Component.literal(timer.text).getVisualOrderText(), true, Font.DisplayMode.NORMAL,
                0xF000F0, dragon.color, 0, 0);
            pose.popPose();
        }
    }

    public static float scale() { return Math.clamp(DragonTimerConfig.get().hudScale, 0.5f, 3f); }
    public static String preview() { return format(100); }
    public static int width(Font font, String text) { return (int) Math.ceil(font.width(text) * scale()); }
    public static int height(Font font) { return (int) Math.ceil(9 * scale()); }

    public static int hudX(int screenWidth, int textWidth) {
        int center = DragonTimerConfig.get().hudX;
        return CpsHud.clampX((center < 0 ? screenWidth / 2 : center) - textWidth / 2, screenWidth, textWidth);
    }

    public static int hudY(int screenHeight, Font font) {
        int y = DragonTimerConfig.get().hudY;
        return CpsHud.clampY(y < 0 ? (int) (screenHeight * 0.4f) : y, screenHeight, height(font));
    }

    public static void drawPreview(GuiGraphicsExtractor graphics, Font font, int x, int y) {
        draw(graphics, font, preview(), Dragon.PURPLE.color, x, y);
    }

    private static void draw(GuiGraphicsExtractor graphics, Font font, String text, int color, int x, int y) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale(), scale());
        graphics.text(font, text, 0, 0, color, true);
        graphics.pose().popMatrix();
    }
}
