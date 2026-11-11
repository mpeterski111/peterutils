package com.peter.peterutils.f7.dragons;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.peter.peterutils.PeterUtilsClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class DragonTimerConfig {
    public static final int DEFAULT_X_PERCENT = 97;
    public static final int DEFAULT_Y_PERCENT = 23;
    static final int DEFAULT_SPAWN_TICKS = 100;
    private static final Gson GSON = new Gson();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-dragon-timers.json");
    private static final DragonTimerConfig INSTANCE = load();

    public boolean enabled = true;
    public int spawnTicks = DEFAULT_SPAWN_TICKS;
    public boolean showMilliseconds;
    public boolean transparentBackground = true;
    Map<String, Integer> calibratedTicks = new HashMap<>();
    public int xPercent = DEFAULT_X_PERCENT;
    public int yPercent = DEFAULT_Y_PERCENT;
    public int hudX = -1;
    public int hudY = -1;
    public float hudScale = 1f;

    public static DragonTimerConfig get() { return INSTANCE; }

    private static DragonTimerConfig load() {
        if (Files.isRegularFile(FILE)) {
            try (var reader = Files.newBufferedReader(FILE)) {
                DragonTimerConfig config = GSON.fromJson(reader, DragonTimerConfig.class);
                if (config != null) {
                    if (config.calibratedTicks == null) config.calibratedTicks = new HashMap<>();
                    return config;
                }
            } catch (IOException | JsonParseException e) {
                PeterUtilsClient.LOGGER.error("Failed to read Dragon Timers config", e);
            }
        }
        return new DragonTimerConfig();
    }

    public void save() {
        try (var writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(this, writer);
        } catch (IOException e) {
            PeterUtilsClient.LOGGER.error("Failed to save Dragon Timers config", e);
        }
    }
}
