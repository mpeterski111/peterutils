package com.peter.peterutils.general.etherwarp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import com.peter.peterutils.PeterUtilsClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class EtherwarpConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-etherwarp.json");
    private static final EtherwarpConfig INSTANCE = load();

    public boolean enabled;
    public String soundId = "minecraft:block.note_block.pling";
    public int volumePercent = 100;
    public int pitchPercent = 100;

    private EtherwarpConfig() { }

    public static EtherwarpConfig get() { return INSTANCE; }

    private static EtherwarpConfig load() {
        if (Files.isRegularFile(FILE)) {
            try (var reader = Files.newBufferedReader(FILE)) {
                EtherwarpConfig config = GSON.fromJson(reader, EtherwarpConfig.class);
                if (config != null) return config;
            } catch (IOException | JsonParseException exception) {
                PeterUtilsClient.LOGGER.error("Failed to read Etherwarp config", exception);
            }
        }
        return new EtherwarpConfig();
    }

    public void save() {
        try (var writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(this, writer);
        } catch (IOException exception) {
            PeterUtilsClient.LOGGER.error("Failed to save Etherwarp config", exception);
        }
    }
}
