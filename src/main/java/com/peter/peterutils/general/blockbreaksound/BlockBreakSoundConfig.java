package com.peter.peterutils.general.blockbreaksound;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Path;

public class BlockBreakSoundConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-block-break-sound.json");
    private static BlockBreakSoundConfig INSTANCE;

    public boolean enabled = false;
    public String soundId = "minecraft:block.note_block.pling";
    public int volumePercent = 100;
    public int pitchPercent = 100;

    public static BlockBreakSoundConfig get() {
        if (INSTANCE == null) INSTANCE = load();
        return INSTANCE;
    }

    private static BlockBreakSoundConfig load() {
        File file = CONFIG_FILE.toFile();
        if (file.exists()) {
            try (Reader reader = new FileReader(file)) {
                BlockBreakSoundConfig config = GSON.fromJson(reader, BlockBreakSoundConfig.class);
                if (config != null) {
                    config.normalize();
                    return config;
                }
            } catch (Exception exception) {
                BlockBreakSoundClient.LOGGER.error("[BlockBreakSound] Failed to load config", exception);
            }
        }
        BlockBreakSoundConfig config = new BlockBreakSoundConfig();
        config.save();
        return config;
    }

    public void normalize() {
        if (soundId == null || soundId.isBlank()) soundId = "minecraft:block.note_block.pling";
        volumePercent = Math.max(0, Math.min(200, volumePercent));
        pitchPercent = Math.max(50, Math.min(200, pitchPercent));
    }

    public void save() {
        normalize();
        try (Writer writer = new FileWriter(CONFIG_FILE.toFile())) {
            GSON.toJson(this, writer);
        } catch (Exception exception) {
            BlockBreakSoundClient.LOGGER.error("[BlockBreakSound] Failed to save config", exception);
        }
    }
}
