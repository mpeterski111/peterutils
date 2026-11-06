package com.peter.peterutils.general.cosmetics;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.peter.peterutils.PeterUtilsClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class CosmeticsConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-cosmetics.json");
    private static final CosmeticsConfig INSTANCE = load();

    public boolean mineconCapeEnabled;
    public String mineconCape = "2016";
    public boolean nickHiderEnabled;
    public String nickname = "Player";

    private CosmeticsConfig() { }

    public static CosmeticsConfig get() { return INSTANCE; }

    private static CosmeticsConfig load() {
        if (Files.isRegularFile(FILE)) {
            try (var reader = Files.newBufferedReader(FILE)) {
                var config = GSON.fromJson(reader, CosmeticsConfig.class);
                if (config != null) return config;
            } catch (IOException | com.google.gson.JsonParseException exception) {
                PeterUtilsClient.LOGGER.error("Failed to read cosmetics config", exception);
            }
        }
        return new CosmeticsConfig();
    }

    public void save() {
        try (var writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(this, writer);
        } catch (IOException exception) {
            PeterUtilsClient.LOGGER.error("Failed to save cosmetics config", exception);
        }
    }
}
