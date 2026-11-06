package com.peter.peterutils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class GuiStyleConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-gui-style.json");
    private static GuiStyleConfig instance;

    static final int DEFAULT_ACCENT = 0xA991FF;
    public int accentRgb = DEFAULT_ACCENT;
    public int enabledTextRgb = 0x8EE6A8;
    public String category;
    public String theme;
    public Boolean customAccent;

    private GuiStyleConfig() { }

    public static GuiStyleConfig get() {
        if (instance == null) {
            try (Reader reader = Files.newBufferedReader(FILE)) {
                instance = GSON.fromJson(reader, GuiStyleConfig.class);
            } catch (Exception ignored) { }
            if (instance == null) instance = new GuiStyleConfig();
        }
        return instance;
    }

    public void save() {
        try (Writer writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(this, writer);
        } catch (Exception e) {
            PeterUtilsClient.LOGGER.error("Failed to save GUI style config", e);
        }
    }
}
