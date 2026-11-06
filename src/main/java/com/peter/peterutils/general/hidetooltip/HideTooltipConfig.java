package com.peter.peterutils.general.hidetooltip;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.file.Path;

public class HideTooltipConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger("hidetooltip");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("hidetooltip.json");

    public boolean tooltipHidden = true;
    /** Raw GLFW key code for the in-GUI toggle keybind. -1 = unbound. */
    public int toggleKeyCode = -1;

    private static HideTooltipConfig INSTANCE;

    public static HideTooltipConfig get() {
        if (INSTANCE == null) INSTANCE = load();
        return INSTANCE;
    }

    public static HideTooltipConfig load() {
        File file = CONFIG_FILE.toFile();
        if (file.exists()) {
            try (Reader r = new FileReader(file)) {
                HideTooltipConfig cfg = GSON.fromJson(r, HideTooltipConfig.class);
                if (cfg != null) return cfg;
            } catch (Exception e) {
                LOGGER.error("[HideTooltip] Failed to load config", e);
            }
        }
        HideTooltipConfig defaults = new HideTooltipConfig();
        defaults.save();
        return defaults;
    }

    public void save() {
        try (Writer w = new FileWriter(CONFIG_FILE.toFile())) {
            GSON.toJson(this, w);
        } catch (Exception e) {
            LOGGER.error("[HideTooltip] Failed to save config", e);
        }
    }
}
