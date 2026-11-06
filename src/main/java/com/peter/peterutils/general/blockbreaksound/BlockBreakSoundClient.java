package com.peter.peterutils.general.blockbreaksound;

import net.fabricmc.fabric.api.event.client.player.ClientPlayerBlockBreakEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BlockBreakSoundClient {
    public static final Logger LOGGER = LoggerFactory.getLogger("peterutils-block-break-sound");

    private BlockBreakSoundClient() { }

    public static void register() {
        ClientPlayerBlockBreakEvents.AFTER.register((world, player, pos, state) -> {
            BlockBreakSoundConfig config = BlockBreakSoundConfig.get();
            if (!config.enabled) return;

            Identifier identifier = Identifier.tryParse(config.soundId);
            if (identifier == null) {
                LOGGER.warn("[BlockBreakSound] Invalid sound ID: {}", config.soundId);
                return;
            }

            SoundEvent sound = SoundEvent.createVariableRangeEvent(identifier);
            player.playSound(sound, config.volumePercent / 100.0F, config.pitchPercent / 100.0F);
        });
    }
}
