package com.peter.peterutils.slayer.miniboss;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.peter.peterutils.PeterUtilsClient;
import com.peter.peterutils.slayer.SlayerHighlightStyle;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class MinibossConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static MinibossConfig instance;
    public boolean enabled;
    public int colorRgb = 0xFFAA00;
    public double lineWidth = 3;
    public double boxPadding = 0.18;
    public double range = 64;
    public String style = "Outline";
    public double fillOpacity = 25;
    public int toggleKeyCode = -1;

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("peterutils-slayer-miniboss.json"); }

    public static MinibossConfig get() {
        if (instance == null) {
            if (Files.isRegularFile(file())) {
                try (var reader = Files.newBufferedReader(file())) { instance = GSON.fromJson(reader, MinibossConfig.class); }
                catch (Exception error) { PeterUtilsClient.LOGGER.error("Could not load Slayer Miniboss ESP settings", error); }
            }
            if (instance == null) instance = new MinibossConfig();
            instance.normalize();
        }
        return instance;
    }

    void normalize() {
        colorRgb &= 0xFFFFFF;
        lineWidth = Double.isFinite(lineWidth) ? Math.clamp(lineWidth, 1, 10) : 3;
        boxPadding = Double.isFinite(boxPadding) ? Math.clamp(boxPadding, 0.04, 0.5) : 0.18;
        range = Double.isFinite(range) ? Math.clamp(range, 16, 128) : 64;
        fillOpacity = Double.isFinite(fillOpacity) ? Math.clamp(fillOpacity, 0, 100) : 25;
        style = SlayerHighlightStyle.from(style).label;
    }

    public void save() {
        normalize();
        Path temporary = null;
        try {
            Files.createDirectories(file().getParent());
            temporary = Files.createTempFile(file().getParent(), "peterutils-slayer-miniboss-", ".tmp");
            try (var writer = Files.newBufferedWriter(temporary)) { GSON.toJson(this, writer); }
            Files.move(temporary, file(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception error) { PeterUtilsClient.LOGGER.error("Could not save Slayer Miniboss ESP settings", error); }
        finally {
            if (temporary != null) {
                try { Files.deleteIfExists(temporary); }
                catch (Exception error) { PeterUtilsClient.LOGGER.warn("Could not remove temporary miniboss settings", error); }
            }
        }
    }
}
