package com.peter.peterutils.f7.storm;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class StormConfig {
    public static final int DEFAULT_ALERTS_X = 3;
    public static final int DEFAULT_ALERTS_Y = 40;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-storm.json");
    private static StormConfig instance;
    public boolean enabled = true;
    public boolean alertsEnabled = true;
    public boolean showCrush = true;
    public boolean showDeath = true;
    public float hudScale = 1f;
    public boolean transparentBackground = false;
    public boolean hideLabel = false;
    public boolean centerScreen = false;
    public int textRgb = 0xA78BFA;
    public int alertsTextRgb = 0x5555FF;
    public int crushTextRgb = 0x5555FF;
    public int alertsHudX = DEFAULT_ALERTS_X;
    public int alertsHudY = DEFAULT_ALERTS_Y;
    public float alertsHudScale = 1f;
    public boolean alertsCentered = false;
    public int deathHudX = -1;
    public int deathHudY = -1;
    public int hudX = 3; public int hudY = 22;

    public static StormConfig get() {
        if (instance == null) {
            try (Reader reader = Files.newBufferedReader(FILE)) {
                instance = GSON.fromJson(reader, StormConfig.class);
            } catch (Exception ignored) { }
            if (instance == null) instance = new StormConfig();
        }
        return instance;
    }

    public void save() {
        try (Writer writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(this, writer);
        } catch (Exception e) {
            com.peter.peterutils.PeterUtilsClient.LOGGER.error("Failed to save Storm config", e);
        }
    }
}

