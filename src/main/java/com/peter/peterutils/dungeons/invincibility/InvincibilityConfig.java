package com.peter.peterutils.dungeons.invincibility;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class InvincibilityConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-invincibility.json");
    private static InvincibilityConfig instance;

    public boolean enabled = true;
    public boolean showSpirit = true;
    public boolean showBonzo = true;
    public boolean showPhoenix = true;
    public boolean showReady = true;
    public boolean showTitle = true;
    public int hudX = 3;
    public int hudY = 48;
    public float scale = 1f;

    public static InvincibilityConfig get() {
        if (instance == null) {
            try (Reader reader = Files.newBufferedReader(FILE)) {
                instance = GSON.fromJson(reader, InvincibilityConfig.class);
            } catch (Exception ignored) { }
            if (instance == null) instance = new InvincibilityConfig();
        }
        return instance;
    }

    public void save() {
        try (Writer writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(this, writer);
        } catch (Exception e) {
            com.peter.peterutils.PeterUtilsClient.LOGGER.error("Failed to save invincibility timer config", e);
        }
    }
}
