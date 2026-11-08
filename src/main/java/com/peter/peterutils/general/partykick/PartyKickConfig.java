package com.peter.peterutils.general.partykick;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.peter.peterutils.PeterUtilsClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class PartyKickConfig {
    private static final Gson GSON = new Gson();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-partykick.json");
    private static final PartyKickConfig INSTANCE = load();

    public boolean enabled = true;

    private PartyKickConfig() { }

    public static PartyKickConfig get() {
        return INSTANCE;
    }

    private static PartyKickConfig load() {
        if (Files.isRegularFile(FILE)) {
            try (var reader = Files.newBufferedReader(FILE)) {
                PartyKickConfig config = GSON.fromJson(reader, PartyKickConfig.class);
                if (config != null) return config;
            } catch (IOException | JsonParseException e) {
                PeterUtilsClient.LOGGER.error("Failed to read Party Kick config", e);
            }
        }
        return new PartyKickConfig();
    }

    void save() {
        try (var writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(this, writer);
        } catch (IOException e) {
            PeterUtilsClient.LOGGER.error("Failed to save Party Kick config", e);
        }
    }
}
