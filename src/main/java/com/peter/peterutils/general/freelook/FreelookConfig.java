package com.peter.peterutils.general.freelook;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.mojang.blaze3d.platform.InputConstants;
import com.peter.peterutils.PeterUtilsClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class FreelookConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-freelook.json");
    private static final FreelookConfig INSTANCE = load();

    public boolean enabled;
    public int keyCode = InputConstants.getKey("key.keyboard.left.alt").getValue();

    private FreelookConfig() { }

    public static FreelookConfig get() { return INSTANCE; }

    private static FreelookConfig load() {
        if (Files.isRegularFile(FILE)) {
            try (var reader = Files.newBufferedReader(FILE)) {
                FreelookConfig config = GSON.fromJson(reader, FreelookConfig.class);
                if (config != null) return config;
            } catch (IOException | JsonParseException exception) {
                PeterUtilsClient.LOGGER.error("Failed to read Freelook config", exception);
            }
        }
        return new FreelookConfig();
    }

    public void save() {
        try (var writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(this, writer);
        } catch (IOException exception) {
            PeterUtilsClient.LOGGER.error("Failed to save Freelook config", exception);
        }
    }
}
