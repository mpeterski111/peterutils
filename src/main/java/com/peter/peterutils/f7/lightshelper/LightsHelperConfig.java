package com.peter.peterutils.f7.lightshelper;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

public final class LightsHelperConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-lights-helper.json");
    private static final Gson GSON = new Gson();
    private static LightsHelperConfig instance;
    public boolean enabled;
    public boolean highlight = true;
    public int highlightRgb = 0xA78BFA;
    public boolean customSound = true;
    public boolean muteVanilla = true;
    public String soundId = "minecraft:block.note_block.pling";
    public int volumePercent = 100;
    public int pitchPercent = 100;

    public static LightsHelperConfig get() {
        if (instance == null) {
            try (var reader = Files.newBufferedReader(FILE)) {
                instance = GSON.fromJson(reader, LightsHelperConfig.class);
            } catch (Exception ignored) { }
            if (instance == null) instance = new LightsHelperConfig();
        }
        return instance;
    }

    public void save() {
        try (var writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(this, writer);
        } catch (Exception e) {
            com.peter.peterutils.PeterUtilsClient.LOGGER.error("Failed to save Lights Helper config", e);
        }
    }
}
