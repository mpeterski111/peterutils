package com.peter.peterutils.general.fullbright;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.peter.peterutils.PeterUtilsClient;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

public final class FullbrightConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static FullbrightConfig instance;
    public boolean enabled;
    public int toggleKeyCode = -1;

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("peterutils-fullbright.json"); }

    public static FullbrightConfig get() {
        if (instance == null) {
            if (Files.isRegularFile(file())) {
                try (var reader = Files.newBufferedReader(file())) {
                    instance = GSON.fromJson(reader, FullbrightConfig.class);
                } catch (Exception error) { PeterUtilsClient.LOGGER.error("Could not load Fullbright settings", error); }
            }
            if (instance == null) instance = new FullbrightConfig();
        }
        return instance;
    }

    public void save() {
        try (var writer = Files.newBufferedWriter(file())) { GSON.toJson(this, writer); }
        catch (Exception error) { PeterUtilsClient.LOGGER.error("Could not save Fullbright settings", error); }
    }
}
