package com.peter.peterutils.general.freelook;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.MinecraftVersionCompat;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/** Keeps the camera angles independent of the player's aiming angles while held. */
public final class Freelook {
    private static LocalPlayer cameraPlayer;
    private static CameraType previousPerspective;
    private static float yaw;
    private static float pitch;
    private static boolean waitForRelease;

    private Freelook() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(Freelook::update);
    }

    public static void update(Minecraft client) {
        FreelookConfig config = FreelookConfig.get();
        boolean held = config.enabled && client.player != null && client.isWindowActive()
            && MinecraftVersionCompat.isKeyDown(client, config.keyCode);
        if (!held) waitForRelease = false;
        if (!held || !client.mouseHandler.isMouseGrabbed() || MinecraftGuiAccess.screen(client) != null
            || client.getCameraEntity() != client.player || client.player.isSleeping()) {
            restore(client);
            return;
        }
        if (cameraPlayer != null && (cameraPlayer != client.player
            || client.options.getCameraType() != CameraType.THIRD_PERSON_BACK)) {
            restore(client);
            waitForRelease = true;
        }
        if (cameraPlayer == null && !waitForRelease) {
            cameraPlayer = client.player;
            previousPerspective = client.options.getCameraType();
            yaw = cameraPlayer.getYRot();
            pitch = cameraPlayer.getXRot();
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    private static void restore(Minecraft client) {
        if (cameraPlayer == null) return;
        if (client.options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
            client.options.setCameraType(previousPerspective);
        }
        cameraPlayer = null;
        previousPerspective = null;
    }

    public static boolean active() { return cameraPlayer != null; }

    public static float yaw() { return yaw; }
    public static float pitch() { return pitch; }

    public static boolean turnCamera(LocalPlayer player, double x, double y) {
        update(Minecraft.getInstance());
        if (cameraPlayer != player) return false;
        yaw = Mth.wrapDegrees(yaw + (float) (x * 0.15));
        pitch = Mth.clamp(pitch + (float) (y * 0.15), -90f, 90f);
        return true;
    }
}
