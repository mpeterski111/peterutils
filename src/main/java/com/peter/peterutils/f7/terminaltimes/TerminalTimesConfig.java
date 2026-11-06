package com.peter.peterutils.f7.terminaltimes;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class TerminalTimesConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-terminal-times.json");
    private static TerminalTimesConfig instance;

    public boolean enabled = true;
    public boolean terminalTimes = true;
    public boolean terminalSplits = true;
    public boolean otherPlayers = true;
    public boolean showTotalLabel = true;
    public int splitColorRgb = 0xFFAA00;
    public Map<String, Double> personalBests = new HashMap<>();

    public static TerminalTimesConfig get() {
        if (instance == null) {
            try (Reader reader = Files.newBufferedReader(FILE)) {
                instance = GSON.fromJson(reader, TerminalTimesConfig.class);
            } catch (Exception ignored) { }
            if (instance == null) instance = new TerminalTimesConfig();
            if (instance.personalBests == null) instance.personalBests = new HashMap<>();
        }
        return instance;
    }

    public void save() {
        try (Writer writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(this, writer);
        } catch (Exception e) {
            com.peter.peterutils.PeterUtilsClient.LOGGER.error("Failed to save Terminal Times config", e);
        }
    }
}
