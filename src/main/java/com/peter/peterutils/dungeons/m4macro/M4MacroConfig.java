package com.peter.peterutils.dungeons.m4macro;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.Path;

public class M4MacroConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("autoclick.json");

    public boolean enabled = false;
    /** Raw GLFW key code for the in-GUI toggle keybind. -1 = unbound. */
    public int toggleKeyCode = -1;

    private static M4MacroConfig INSTANCE;

    public static M4MacroConfig get() {
        if (INSTANCE == null) INSTANCE = load();
        return INSTANCE;
    }

    public static M4MacroConfig load() {
        File file = CONFIG_FILE.toFile();
        if (file.exists()) {
            try (Reader r = new FileReader(file)) {
                M4MacroConfig cfg = GSON.fromJson(r, M4MacroConfig.class);
                if (cfg != null) return cfg;
            } catch (Exception e) {
                M4MacroMod.LOGGER.error("[M4Macro] Failed to load config", e);
            }
        }
        M4MacroConfig defaults = new M4MacroConfig();
        defaults.save();
        return defaults;
    }

    public void save() {
        try (Writer w = new FileWriter(CONFIG_FILE.toFile())) {
            GSON.toJson(this, w);
        } catch (Exception e) {
            M4MacroMod.LOGGER.error("[M4Macro] Failed to save config", e);
        }
    }
}
