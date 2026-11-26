package com.peter.peterutils.general.etherwarp;

import com.peter.peterutils.ChatMessages;
import com.peter.peterutils.PeterUtilsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import java.util.Locale;

public final class EtherwarpHelper {
    private static ClientLevel level;
    private static Vec3 origin;
    private static long usedAt;
    private static boolean playingCustomSound;
    private static int diagnosticSounds;

    private EtherwarpHelper() { }

    public static void onUse() {
        origin = null;
        Minecraft client = Minecraft.getInstance();
        if (!EtherwarpConfig.get().enabled || client.player == null || client.player.isShiftKeyDown()) return;
        if (!holdingAotv(client.player)) return;
        level = client.level;
        origin = client.player.position();
        usedAt = System.nanoTime();
    }

    private static boolean holdingAotv(LocalPlayer player) {
        CustomData data = player.getMainHandItem().get(DataComponents.CUSTOM_DATA);
        if (data != null) {
            var tag = data.copyTag();
            String id = tag.getString("id").orElseGet(() -> tag.getCompound("ExtraAttributes")
                .flatMap(attributes -> attributes.getString("id")).orElse(""));
            if (id.equals("ASPECT_OF_THE_VOID")) return true;
        }
        String name = player.getMainHandItem().getHoverName().getString()
            .replaceAll("(?i)§[0-9a-fk-or]", "").toLowerCase(Locale.ROOT);
        return name.contains("aspect of the void");
    }

    public static boolean replaceSound(SoundInstance sound) {
        Minecraft client = Minecraft.getInstance();
        if (playingCustomSound || !EtherwarpConfig.get().enabled || client.player == null) return false;
        boolean recentUse = client.level == level && origin != null && System.nanoTime() - usedAt <= 1_000_000_000L;
        Vec3 position = new Vec3(sound.getX(), sound.getY(), sound.getZ());
        double distance = position.distanceToSqr(client.player.position());
        // The server can send the cue at the departure point after the player has already moved.
        boolean nearby = distance <= 16 * 16
            || recentUse && position.distanceToSqr(origin) <= 16;
        String id = sound.getIdentifier().toString();
        if (diagnosticSounds < 20 && (recentUse || holdingAotv(client.player) && nearby)) {
            diagnosticSounds++;
            PeterUtilsClient.LOGGER.info("[AOTV sound] id={} distance={} sneaking={} recentUse={}",
                id, Math.sqrt(distance), client.player.isShiftKeyDown(), recentUse);
        }
        if (!TeleportSoundPolicy.shouldReplace(id, client.player.isShiftKeyDown(), recentUse,
            holdingAotv(client.player), nearby, sound.isRelative())) return false;
        return playSound(false);
    }

    public static void previewSound() { playSound(true); }

    private static boolean playSound(boolean reportInvalid) {
        Minecraft client = Minecraft.getInstance();
        EtherwarpConfig config = EtherwarpConfig.get();
        Identifier id = Identifier.tryParse(config.soundId == null ? "" : config.soundId.strip());
        if (id == null || !client.getSoundManager().getAvailableSounds().contains(id)) {
            if (reportInvalid && client.player != null) {
                client.player.sendSystemMessage(ChatMessages.grey("Unknown sound ID: " + config.soundId));
            }
            return false;
        }
        playingCustomSound = true;
        try {
            client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(id),
                Math.clamp(config.pitchPercent / 100f, 0.5f, 2f), Math.clamp(config.volumePercent / 100f, 0f, 2f)));
        } finally {
            playingCustomSound = false;
        }
        return true;
    }
}
