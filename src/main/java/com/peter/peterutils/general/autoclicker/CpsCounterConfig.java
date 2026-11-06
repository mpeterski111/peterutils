package com.peter.peterutils.general.autoclicker;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

/** Independent counter settings, migrated once from the legacy autoclicker config. */
public final class CpsCounterConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-cps-counter.json");
    private static CpsCounterConfig instance;
    public boolean enabled;
    public AutoclickerConfig.CpsCounterStyle cpsCounterStyle = AutoclickerConfig.CpsCounterStyle.CPS_PREFIX;
    public int cpsBackgroundTransparency = 31;
    public int cpsTextRgb = 0xA78BFA;
    public int cpsHudX = 3, cpsHudY = 3;
    public float hudScale = 1f;

    public static CpsCounterConfig get() {
        if (instance == null) {
            if (Files.exists(FILE)) {
                try (var reader = Files.newBufferedReader(FILE)) { instance = GSON.fromJson(reader, CpsCounterConfig.class); }
                catch (Exception e) { com.peter.peterutils.PeterUtilsClient.LOGGER.error("Failed to load CPS settings", e); }
            }
            if (instance == null) {
                instance = new CpsCounterConfig();
                var old = AutoclickerConfig.get();
                instance.enabled = old.showCpsCounter;
                instance.cpsCounterStyle = old.cpsCounterStyle;
                instance.cpsBackgroundTransparency = old.cpsBackgroundTransparency;
                instance.cpsTextRgb = old.cpsTextRgb;
                instance.cpsHudX = old.cpsHudX;
                instance.cpsHudY = old.cpsHudY;
                instance.hudScale = old.hudScale;
                instance.save();
            }
            if (instance.cpsCounterStyle == null || instance.cpsCounterStyle == AutoclickerConfig.CpsCounterStyle.OFF)
                instance.cpsCounterStyle = AutoclickerConfig.CpsCounterStyle.CPS_PREFIX;
        }
        return instance;
    }
    public void save() {
        try (var writer = Files.newBufferedWriter(FILE)) { GSON.toJson(this, writer); }
        catch (Exception e) { com.peter.peterutils.PeterUtilsClient.LOGGER.error("Failed to save CPS settings", e); }
    }
}
