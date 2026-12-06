package com.peter.peterutils.dungeons.warpcooldown;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.peter.peterutils.PeterUtilsClient;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public final class WarpCooldownConfig {
    private static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().create();

    private static final Path FILE = FabricLoader.getInstance()
            .getConfigDir().resolve("peterutils-warp-cooldown.json");

    private static final WarpCooldownConfig INSTANCE = load();

    public boolean enabled = true;
    public int horizontal = 50;
    public int vertical = 10;
    public int scalePercent = 100;
    public int textRgb = 0xFFFFFF;

    public static WarpCooldownConfig get() {
        return INSTANCE;
    }

    private static WarpCooldownConfig load() {
        if (Files.isRegularFile(FILE)) {
            try (var reader = Files.newBufferedReader(FILE)) {
                WarpCooldownConfig config =
                        GSON.fromJson(reader, WarpCooldownConfig.class);

                if (config != null) return config;
            } catch (Exception error) {
                PeterUtilsClient.LOGGER.error(
                        "Couldn't load Warp Cooldown settings", error);
            }
        }

        return new WarpCooldownConfig();
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());

            try (var writer = Files.newBufferedWriter(FILE)) {
                GSON.toJson(this, writer);
            }
        } catch (Exception error) {
            PeterUtilsClient.LOGGER.error(
                    "Couldn't save Warp Cooldown settings", error);
        }
    }
}
