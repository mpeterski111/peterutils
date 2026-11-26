package com.peter.peterutils.general.etherwarp;

import com.peter.peterutils.ChatMessages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.player.LocalPlayer;
import java.util.Locale;

public final class EtherwarpHelper {
    private static ClientLevel level;
    private static Vec3 origin;
    private static long usedAt;
    private static boolean playingCustomSound;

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
        String name = player.getMainHandItem().getHoverName().getString()
            .replaceAll("(?i)§[0-9a-fk-or]", "").toLowerCase(Locale.ROOT);
        return name.contains("aspect of the void");
    }

    public static boolean replaceSound(SoundInstance sound) {
        Minecraft client = Minecraft.getInstance();
        if (playingCustomSound || !EtherwarpConfig.get().enabled || client.player == null
            || client.player.isShiftKeyDown()
            || !sound.getIdentifier().toString().equals("minecraft:entity.enderman.teleport")) return false;
        boolean recentUse = client.level == level && origin != null && System.nanoTime() - usedAt <= 1_000_000_000L;
        if (!recentUse && !holdingAotv(client.player)) return false;
        Vec3 position = new Vec3(sound.getX(), sound.getY(), sound.getZ());
        boolean nearby = position.distanceToSqr(client.player.position()) <= 16
            || recentUse && position.distanceToSqr(origin) <= 16;
        if (!nearby && !(recentUse && sound.isRelative())) return false;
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
