package com.peter.peterutils.f7.dragons;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.peter.peterutils.PeterUtilsClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** M7 dragon timer presentation, HUD placement, and health display toggle. */
public final class DragonTimerConfig {
    private static final Gson GSON = new Gson();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-dragon-timers.json");
    private static final DragonTimerConfig INSTANCE = load();

    public int schemaVersion = 2;
    public boolean enabled = true;
    public boolean dragonTimer = true;
    public boolean dragonHealth = true;
    public DragonTimerStyle timerStyle = DragonTimerStyle.MILLISECONDS;
    public boolean timerSymbol = true;
    // Noamm defaults: horizontally centered, 40% down the screen, scale 3.
    public int hudX = -1;
    public int hudY = -1;
    public float hudScale = 3f;

    public static DragonTimerConfig get() { return INSTANCE; }

    private static DragonTimerConfig load() {
        DragonTimerConfig config = new DragonTimerConfig();
        if (Files.isRegularFile(FILE)) {
            try (var reader = Files.newBufferedReader(FILE)) {
                JsonObject json = GSON.fromJson(reader, JsonObject.class);
                if (json != null && json.has("schemaVersion") && json.get("schemaVersion").getAsInt() == 2) {
                    config = GSON.fromJson(json, DragonTimerConfig.class);
                    if (config.timerStyle == null) config.timerStyle = DragonTimerStyle.MILLISECONDS;
                    return config;
                }
            } catch (IOException | JsonParseException | IllegalStateException | NumberFormatException e) {
                PeterUtilsClient.LOGGER.error("Failed to read Dragon Timers config", e);
            }
        }
        // Migrate only this module, replacing every legacy dragon setting with Noamm defaults.
        config.save();
        return config;
    }

    public void save() {
        try (var writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(this, writer);
        } catch (IOException e) {
            PeterUtilsClient.LOGGER.error("Failed to save Dragon Timers config", e);
        }
    }
}
