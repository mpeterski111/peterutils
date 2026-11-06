package com.peter.peterutils.f7.autoss;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.Path;

public class AutoSSConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("autoss.json");

    // ── fields (match original Settings) ──────────────────────────────────
    public boolean enabled   = false;
    public boolean showSolver = true;
    public int     delay     = 0;
    public int startClicks = 3;
    public int startClickDelay = 3;
    public boolean autoStartOnAim = true;
    public boolean noSwing   = false;
    public boolean rotations = true;
    public boolean noRotate = false;
    public boolean showNoRotateToPlayers = false;
    public int rotationSpeed = 20;
    public int minTurnTicks = 5;
    public boolean ssSkip = true;
    public boolean blockWrongClicks = false;

    // ── singleton ──────────────────────────────────────────────────────────
    private static AutoSSConfig INSTANCE;

    public static AutoSSConfig get() {
        if (INSTANCE == null) INSTANCE = load();
        return INSTANCE;
    }

    // ── persistence ────────────────────────────────────────────────────────
    public static AutoSSConfig load() {
        File file = CONFIG_FILE.toFile();
        if (file.exists()) {
            try (Reader r = new FileReader(file)) {
                AutoSSConfig cfg = GSON.fromJson(r, AutoSSConfig.class);
                if (cfg != null) return cfg;
            } catch (Exception e) {
                AutoSSMod.LOGGER.error("[AutoSS] Failed to load config", e);
            }
        }
        AutoSSConfig defaults = new AutoSSConfig();
        defaults.save();
        return defaults;
    }

    public void save() {
        try (Writer w = new FileWriter(CONFIG_FILE.toFile())) {
            GSON.toJson(this, w);
        } catch (Exception e) {
            AutoSSMod.LOGGER.error("[AutoSS] Failed to save config", e);
        }
    }
}
