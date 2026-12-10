package com.peter.peterutils.general.ragtimer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.peter.peterutils.PeterUtilsClient;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class RagTimerConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static RagTimerConfig instance;
    public boolean enabled = true;
    public boolean showChannel = true;
    public boolean showLabel = true;
    public boolean milliseconds;
    public double scale = 2;
    public double verticalPercent = 40;
    public int buffRgb = 0x55FF55;
    public int channelRgb = 0xFFAA00;
    public int toggleKeyCode = -1;

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("peterutils-rag-timer.json"); }

    public static RagTimerConfig get() {
        if (instance == null) {
            if (Files.isRegularFile(file())) {
                try (var reader = Files.newBufferedReader(file())) { instance = GSON.fromJson(reader, RagTimerConfig.class); }
                catch (Exception error) { PeterUtilsClient.LOGGER.error("Could not load Rag Timer settings", error); }
            }
            if (instance == null) instance = new RagTimerConfig();
            instance.normalize();
        }
        return instance;
    }

    void normalize() {
        scale = Double.isFinite(scale) ? Math.clamp(scale, 0.5, 4) : 2;
        verticalPercent = Double.isFinite(verticalPercent) ? Math.clamp(verticalPercent, 0, 100) : 40;
        buffRgb &= 0xFFFFFF;
        channelRgb &= 0xFFFFFF;
    }

    public void save() {
        normalize();
        Path temporary = null;
        try {
            Files.createDirectories(file().getParent());
            temporary = Files.createTempFile(file().getParent(), "peterutils-rag-timer-", ".tmp");
            try (var writer = Files.newBufferedWriter(temporary)) { GSON.toJson(this, writer); }
            Files.move(temporary, file(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception error) { PeterUtilsClient.LOGGER.error("Could not save Rag Timer settings", error); }
        finally {
            if (temporary != null) try { Files.deleteIfExists(temporary); }
            catch (Exception error) { PeterUtilsClient.LOGGER.warn("Could not remove temporary Rag Timer settings", error); }
        }
    }
}
