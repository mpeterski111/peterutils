package com.peter.peterutils.dungeons.secrettimers;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class SecretTimersConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-secret-timers.json");
    private static SecretTimersConfig instance;

    public boolean enabled = true;
    public boolean showTitle = true;
    /** 0 = first secret until completion, 1 = total time spent in the room. */
    public int timingMode;
    public float hudScale = 2f;
    public int hudX = -1;
    public int hudY = -1;
    public int textRgb = 0xFFAA00;

    private SecretTimersConfig() { }

    public static SecretTimersConfig get() {
        if (instance == null) {
            try (Reader reader = Files.newBufferedReader(FILE)) {
                instance = GSON.fromJson(reader, SecretTimersConfig.class);
            } catch (Exception ignored) { }
            if (instance == null) instance = new SecretTimersConfig();
        }
        return instance;
    }

    public void save() {
        try (Writer writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(this, writer);
        } catch (Exception e) {
            com.peter.peterutils.PeterUtilsClient.LOGGER.error("Failed to save secret timers config", e);
        }
    }
}
