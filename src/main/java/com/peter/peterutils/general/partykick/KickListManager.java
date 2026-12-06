package com.peter.peterutils.general.partykick;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonIOException;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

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
    private static boolean loadFailed;
    private static final Pattern IGN = Pattern.compile("[A-Za-z0-9_]{1,16}");

    private KickListManager() {}

    /** Call once from PeterUtilsClient#onInitializeClient(), before /sl or the config screen are used. */
    public static void load() {
        try {
            if (!Files.exists(FILE)) {
                return;
            }
            try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
                Map<String, String> loaded = GSON.fromJson(reader, MAP_TYPE);
                if (loaded != null) entries = normalizeEntries(loaded);
            }
        } catch (IOException | JsonParseException e) {
            loadFailed = true;
            com.peter.peterutils.PeterUtilsClient.LOGGER.error("Could not read party kick list {}", FILE, e);
        }
    }

    private static boolean save(Map<String, String> updated) {
        if (loadFailed) return false;
        Path temp = null;
        try {
            Files.createDirectories(CONFIG_DIR);
            temp = Files.createTempFile(CONFIG_DIR, "kicklist-", ".tmp");
            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                GSON.toJson(updated, MAP_TYPE, writer);
            }
            try {
                Files.move(temp, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
            entries = updated;
            return true;
        } catch (IOException | JsonIOException e) {
            com.peter.peterutils.PeterUtilsClient.LOGGER.error("Could not save party kick list {}", FILE, e);
            return false;
        } finally {
            if (temp != null) {
                try { Files.deleteIfExists(temp); } catch (IOException ignored) { }
            }
        }
    }

    public static boolean add(String ign, String reason) {
        if (!validIgn(ign)) return false;
        Map<String, String> updated = new LinkedHashMap<>(entries);
        updated.put(normalize(ign), normalizeReason(reason));
        return updated.equals(entries) || save(updated);
    }

    public static boolean remove(String ign) {
        Map<String, String> updated = new LinkedHashMap<>(entries);
        return updated.remove(normalize(ign)) != null && save(updated);
    }

    public static boolean contains(String ign) {
        return entries.containsKey(normalize(ign));
    }

    public static String getReason(String ign) {
        return entries.get(normalize(ign));
    }

    public static Map<String, String> getAll() {
        return Collections.unmodifiableMap(entries);
    }

    public static void replaceAll(Map<String, String> newEntries) {
        save(normalizeEntries(newEntries));
    }

    private static Map<String, String> normalizeEntries(Map<String, String> newEntries) {
        Map<String, String> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : newEntries.entrySet()) {
            normalized.put(normalize(e.getKey()), normalizeReason(e.getValue()));
        }
        return normalized;
    }

    static boolean validIgn(String ign) {
        return IGN.matcher(ign).matches();
    }

    private static String normalizeReason(String reason) {
        return reason == null || reason.isBlank() ? "No reason given" : reason.strip();
    }

    private static String normalize(String ign) {
        return ign.strip().toLowerCase(Locale.ROOT);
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
