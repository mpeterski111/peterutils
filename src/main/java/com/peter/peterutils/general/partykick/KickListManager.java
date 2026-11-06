package com.peter.peterutils.general.partykick;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Stores the /sl kick list as config/peterutils/kicklist.json (ign -> reason).
 * Keys are stored lowercase so lookups are case-insensitive.
 */
public class KickListManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir().resolve("peterutils");
    private static final Path FILE = CONFIG_DIR.resolve("kicklist.json");
    private static final Type MAP_TYPE = new TypeToken<LinkedHashMap<String, String>>() {}.getType();

    private static Map<String, String> entries = new LinkedHashMap<>();

    private KickListManager() {}

    /** Call once from PeterUtilsClient#onInitializeClient(), before /sl or the config screen are used. */
    public static void load() {
        try {
            if (!Files.exists(FILE)) {
                entries = new LinkedHashMap<>();
                save();
                return;
            }
            try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
                Map<String, String> loaded = GSON.fromJson(reader, MAP_TYPE);
                entries = loaded != null ? loaded : new LinkedHashMap<>();
            }
        } catch (IOException e) {
            e.printStackTrace();
            entries = new LinkedHashMap<>();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_DIR);
            try (Writer writer = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
                GSON.toJson(entries, MAP_TYPE, writer);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void add(String ign, String reason) {
        entries.put(normalize(ign), reason.isBlank() ? "No reason given" : reason);
        save();
    }

    public static boolean remove(String ign) {
        boolean removed = entries.remove(normalize(ign)) != null;
        if (removed) save();
        return removed;
    }

    public static boolean contains(String ign) {
        return entries.containsKey(normalize(ign));
    }

    public static String getReason(String ign) {
        return entries.get(normalize(ign));
    }

    public static Map<String, String> getAll() {
        return entries;
    }

    public static void replaceAll(Map<String, String> newEntries) {
        Map<String, String> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : newEntries.entrySet()) {
            normalized.put(normalize(e.getKey()), e.getValue());
        }
        entries = normalized;
        save();
    }

    private static String normalize(String ign) {
        return ign.toLowerCase(Locale.ROOT);
    }

    // ---- Helpers for the Cloth Config string-list entry ("ign: reason" per line) ----

    public static List<String> toStringList() {
        List<String> list = new ArrayList<>();
        for (Map.Entry<String, String> e : entries.entrySet()) {
            list.add(e.getKey() + ": " + e.getValue());
        }
        return list;
    }

    public static void fromStringList(List<String> lines) {
        Map<String, String> parsed = new LinkedHashMap<>();
        for (String line : lines) {
            if (line == null || line.isBlank()) continue;
            int idx = line.indexOf(':');
            if (idx < 0) continue;
            String ign = line.substring(0, idx).trim();
            String reason = line.substring(idx + 1).trim();
            if (!ign.isEmpty()) {
                parsed.put(normalize(ign), reason.isEmpty() ? "No reason given" : reason);
            }
        }
        replaceAll(parsed);
    }
}
