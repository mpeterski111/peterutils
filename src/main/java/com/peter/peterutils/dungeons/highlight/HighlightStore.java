package com.peter.peterutils.dungeons.highlight;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Blade-style saved boxes, separated by room identity instead of global world positions. */
public final class HighlightStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path path;
    private Settings settings = new Settings();

    public record Marker(HighlightGeometry.Bounds box, int color, boolean throughWalls, String style, int lineWidth) { }

    public static final class Settings {
        public boolean enabled = true;
        public int colorRgb = 0x55FFFF;
        public int opacity = 35;
        public boolean throughWalls = true;
        public String style = "Filled";
        public int lineWidth = 2;
        public boolean hideInside = true;
        public Map<String, List<Marker>> rooms = new LinkedHashMap<>();

        public boolean drawFill() { return opacity > 0 && !"Outline".equals(style); }
        public boolean drawOutline() { return !"Filled".equals(style); }
        public int fillColor(Marker marker) {
            return (Math.round(Math.clamp(opacity, 0, 100) * 255f / 100f) << 24) | (marker.color & 0xFFFFFF);
        }
    }

    public HighlightStore(Path path) { this.path = path.toAbsolutePath(); }
    public Settings settings() { return settings; }
    public List<Marker> markers(String room) { return List.copyOf(settings.rooms.getOrDefault(room, List.of())); }

    public boolean add(String room, Marker marker) {
        List<Marker> markers = settings.rooms.computeIfAbsent(room, ignored -> new ArrayList<>());
        if (markers.stream().anyMatch(existing -> existing.box.equals(marker.box))) return false;
        markers.add(marker);
        return true;
    }

    public boolean remove(String room, HighlightGeometry.Bounds box) {
        List<Marker> markers = settings.rooms.get(room);
        if (markers == null) return false;
        boolean removed = markers.removeIf(marker -> marker.box.equals(box));
        if (markers.isEmpty()) settings.rooms.remove(room);
        return removed;
    }

    public int clear(String room) {
        List<Marker> removed = settings.rooms.remove(room);
        return removed == null ? 0 : removed.size();
    }

    public void transaction(Runnable action) throws IOException {
        String previous = GSON.toJson(settings);
        try { action.run(); save(); }
        catch (IOException | RuntimeException exception) {
            settings = GSON.fromJson(previous, Settings.class);
            throw exception;
        }
    }

    public void load() throws IOException {
        if (!Files.isRegularFile(path)) return;
        Settings loaded;
        try (var reader = Files.newBufferedReader(path)) {
            loaded = GSON.fromJson(reader, Settings.class);
        } catch (JsonParseException exception) {
            throw new IOException("Invalid highlight JSON", exception);
        }
        if (loaded == null || loaded.rooms == null) throw new IOException("Missing highlight data");
        loaded.opacity = Math.clamp(loaded.opacity, 0, 100);
        loaded.lineWidth = Math.clamp(loaded.lineWidth, 1, 6);
        if (!List.of("Outline", "Filled", "Both").contains(loaded.style == null ? "" : loaded.style)) loaded.style = "Filled";
        Map<String, List<Marker>> rooms = new LinkedHashMap<>();
        loaded.rooms.forEach((key, markers) -> {
            if (key == null || markers == null) return;
            List<Marker> valid = markers.stream().filter(marker -> marker != null && marker.box != null && marker.box.valid())
                .map(marker -> new Marker(marker.box, marker.color, marker.throughWalls,
                    List.of("Outline", "Filled", "Both").contains(marker.style == null ? "" : marker.style) ? marker.style : "Filled",
                    Math.clamp(marker.lineWidth, 1, 6))).distinct().toList();
            if (!valid.isEmpty()) rooms.put(key, new ArrayList<>(valid));
        });
        loaded.rooms = rooms;
        settings = loaded;
    }

    public void save() throws IOException {
        Files.createDirectories(path.getParent());
        Path temporary = Files.createTempFile(path.getParent(), "peterutils-highlights-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temporary)) { GSON.toJson(settings, writer); }
            try {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally { Files.deleteIfExists(temporary); }
    }
}
