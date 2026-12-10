package com.peter.peterutils.dungeons.starmob;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.peter.peterutils.PeterUtilsClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class StarMobConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-star-mob-esp.json");
    private static final StarMobConfig INSTANCE = load();

    public boolean enabled;
    public String style = "Outline";
    public int lineWidth = 3;
    public int fillOpacity = 25;
    public boolean hideInvisible = true;
    public boolean outlineContrast = true;
    public int starRgb = 0x00FF00;
    public int tankRgb = 0xFF0000;
    public int miniRgb = 0xFFFF00;
    public int felRgb = 0x00FFFF;

    public static StarMobConfig get() { return INSTANCE; }

    private static StarMobConfig load() {
        if (Files.isRegularFile(FILE)) {
            try (var reader = Files.newBufferedReader(FILE)) {
                StarMobConfig config = GSON.fromJson(reader, StarMobConfig.class);
                if (config != null) {
                    if (!"Filled".equals(config.style) && !"Both".equals(config.style)) config.style = "Outline";
                    config.lineWidth = Math.clamp(config.lineWidth, 1, 6);
                    config.fillOpacity = Math.clamp(config.fillOpacity, 5, 100);
                    return config;
                }
            } catch (IOException | JsonParseException exception) {
                PeterUtilsClient.LOGGER.error("Couldn't load Star Mob ESP settings", exception);
            }
        }
        return new StarMobConfig();
    }

    public int color(StarMobNames.Kind kind) {
        return switch (kind) {
            case STAR -> starRgb;
            case TANK -> tankRgb;
            case MINI -> miniRgb;
            case FEL -> felRgb;
        };
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (var writer = Files.newBufferedWriter(FILE)) { GSON.toJson(this, writer); }
        } catch (IOException exception) {
            PeterUtilsClient.LOGGER.error("Couldn't save Star Mob ESP settings", exception);
        }
    }
}
