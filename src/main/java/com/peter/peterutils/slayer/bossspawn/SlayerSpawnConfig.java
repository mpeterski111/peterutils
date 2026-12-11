package com.peter.peterutils.slayer.bossspawn;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.peter.peterutils.PeterUtilsClient;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class SlayerSpawnConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static SlayerSpawnConfig instance;
    public Alert boss = new Alert();
    public Alert miniboss = new Alert(0xFFAA00);

    public static final class Alert {
        public boolean enabled = true;
        public boolean showTitle = true;
        public double scale = 2;
        public double duration = 2;
        public int textRgb = 0xFFFFFF;

        public Alert() { }
        Alert(int color) { textRgb = color; }

        private void normalize() {
            scale = Double.isFinite(scale) ? Math.clamp(scale, 0.5, 4) : 2;
            duration = Double.isFinite(duration) ? Math.clamp(duration, 0.5, 10) : 2;
            textRgb &= 0xFFFFFF;
        }
    }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("peterutils-slayer-spawn-alerts.json"); }

    public static SlayerSpawnConfig get() {
        if (instance == null) {
            if (Files.isRegularFile(file())) {
                try (var reader = Files.newBufferedReader(file())) { instance = GSON.fromJson(reader, SlayerSpawnConfig.class); }
                catch (Exception error) { PeterUtilsClient.LOGGER.error("Could not load Slayer Boss Spawned settings", error); }
            }
            if (instance == null) instance = new SlayerSpawnConfig();
            instance.normalize();
        }
        return instance;
    }

    void normalize() {
        if (boss == null) boss = new Alert();
        if (miniboss == null) miniboss = new Alert(0xFFAA00);
        boss.normalize();
        miniboss.normalize();
    }

    Alert alert(SlayerSpawnState.Kind kind) { return kind == SlayerSpawnState.Kind.BOSS ? boss : miniboss; }

    public void save() {
        normalize();
        Path temporary = null;
        try {
            Files.createDirectories(file().getParent());
            temporary = Files.createTempFile(file().getParent(), "peterutils-slayer-spawn-", ".tmp");
            try (var writer = Files.newBufferedWriter(temporary)) { GSON.toJson(this, writer); }
            Files.move(temporary, file(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception error) { PeterUtilsClient.LOGGER.error("Could not save Slayer Boss Spawned settings", error); }
        finally {
            if (temporary != null) try { Files.deleteIfExists(temporary); }
            catch (Exception error) { PeterUtilsClient.LOGGER.warn("Could not remove temporary slayer spawn settings", error); }
        }
    }
}
