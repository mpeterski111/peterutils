package com.peter.peterutils.dungeons.relic;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class RelicConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-relic.json");
    private static RelicConfig instance;

    public boolean auraEnabled;
    public boolean triggerbotEnabled;
    public boolean timerEnabled = true;
    public int auraRange = 3;
    public int auraDelayMs = 200;
    public int triggerbotDelayMs = 150;
    public float timerScale = 1f;
    public int timerX = -1;
    public int timerY = 45;
    public int timerTextRgb = 0xFFFFFF;
    public boolean timerTransparentBackground;
    public int spawnTicks = 61;
    public boolean showMilliseconds;

    public static RelicConfig get() {
        if (instance == null) {
            try (Reader reader = Files.newBufferedReader(FILE)) {
                instance = GSON.fromJson(reader, RelicConfig.class);
            } catch (Exception ignored) { }
            if (instance == null) instance = new RelicConfig();
        }
        return instance;
    }

    public void save() {
        try (Writer writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(this, writer);
        } catch (Exception e) {
            com.peter.peterutils.PeterUtilsClient.LOGGER.error("Failed to save relic config", e);
        }
    }
}
