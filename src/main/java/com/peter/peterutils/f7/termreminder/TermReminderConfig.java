package com.peter.peterutils.f7.termreminder;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class TermReminderConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-term-reminder.json");
    private static TermReminderConfig instance;
    public boolean enabled = true;
    public boolean centered = true;
    public float scale = 1.0f;
    public int textRgb = 0xA78BFA;
    public int hudX = -1; public int hudY = -1;

    public static TermReminderConfig get() {
        if (instance == null) {
            try (Reader reader = Files.newBufferedReader(FILE)) {
                instance = GSON.fromJson(reader, TermReminderConfig.class);
            } catch (Exception ignored) { }
            if (instance == null) instance = new TermReminderConfig();
        }
        return instance;
    }

    public void save() {
        try (Writer writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(this, writer);
        } catch (Exception e) {
            com.peter.peterutils.PeterUtilsClient.LOGGER.error("Failed to save Term Reminder config", e);
        }
    }
}


