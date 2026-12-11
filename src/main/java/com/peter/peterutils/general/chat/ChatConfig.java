package com.peter.peterutils.general.chat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ChatConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-chat.json");
    private static ChatConfig instance;
    public boolean enabled = true;
    public boolean shiftClickCopy = true;
    public boolean showCursor;

    public static ChatConfig get() {
        if (instance == null) {
            try (Reader reader = Files.newBufferedReader(FILE)) {
                instance = GSON.fromJson(reader, ChatConfig.class);
            } catch (Exception ignored) { }
            if (instance == null) instance = new ChatConfig();
        }
        return instance;
    }

    public void save() {
        try (Writer writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(this, writer);
        } catch (Exception e) {
            com.peter.peterutils.PeterUtilsClient.LOGGER.error("Failed to save Chat config", e);
        }
    }
}
