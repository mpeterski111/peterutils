package com.peter.peterutils.slayer.sven;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.peter.peterutils.PeterUtilsClient;
import com.peter.peterutils.slayer.SlayerHighlightStyle;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public final class SvenConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static SvenConfig instance;
    public boolean enabled;
    public boolean outline = true;
    public String highlightStyle = "Outline";
    public double fillOpacity = 25;
    public boolean label = true;
    public boolean hideUnpossessed;
    public int colorRgb = 0x55FF55;
    public double lineWidth = 4;
    public double outlinePadding = 0.18;
    public int toggleKeyCode = -1;

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("peterutils-sven.json"); }

    public static SvenConfig get() {
        if (instance == null) {
            if (Files.isRegularFile(file())) {
                try (var reader = Files.newBufferedReader(file())) { instance = GSON.fromJson(reader, SvenConfig.class); }
                catch (Exception error) { PeterUtilsClient.LOGGER.error("Could not load Sven Helper settings", error); }
            }
            if (instance == null) instance = new SvenConfig();
            instance.lineWidth = Double.isFinite(instance.lineWidth) ? Math.clamp(instance.lineWidth, 1, 10) : 4;
            instance.outlinePadding = Double.isFinite(instance.outlinePadding) ? Math.clamp(instance.outlinePadding, 0.04, 0.5) : 0.18;
            instance.colorRgb &= 0xFFFFFF;
            instance.highlightStyle = SlayerHighlightStyle.from(instance.highlightStyle).label;
            instance.fillOpacity = Double.isFinite(instance.fillOpacity) ? Math.clamp(instance.fillOpacity, 0, 100) : 25;
        }
        return instance;
    }

    public void save() {
        try {
            Files.createDirectories(file().getParent());
            try (var writer = Files.newBufferedWriter(file())) { GSON.toJson(this, writer); }
        } catch (Exception error) { PeterUtilsClient.LOGGER.error("Could not save Sven Helper settings", error); }
    }
}
