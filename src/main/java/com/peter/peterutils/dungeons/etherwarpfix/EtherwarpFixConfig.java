package com.peter.peterutils.dungeons.etherwarpfix;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.peter.peterutils.PeterUtilsClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class EtherwarpFixConfig {
    private static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().create();

    private static final Path FILE = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("peterutils-etherwarp-fix.json");

    private static final EtherwarpFixConfig INSTANCE = load();

    public boolean enabled = false;

    public static EtherwarpFixConfig get() {
        return INSTANCE;
    }

    private static EtherwarpFixConfig load() {
        if (Files.isRegularFile(FILE)) {
            try (var reader = Files.newBufferedReader(FILE)) {
                EtherwarpFixConfig config =
                        GSON.fromJson(reader, EtherwarpFixConfig.class);

                if (config != null) {
                    return config;
                }
            } catch (IOException | JsonParseException exception) {
                PeterUtilsClient.LOGGER.error(
                        "Couldn't load Etherwarp Fix settings",
                        exception
                );
            }
        }

        return new EtherwarpFixConfig();
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());

            try (var writer = Files.newBufferedWriter(FILE)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException exception) {
            PeterUtilsClient.LOGGER.error(
                    "Couldn't save Etherwarp Fix settings",
                    exception
            );
        }
    }
}
