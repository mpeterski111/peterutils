package com.peter.peterutils.general.slotlocking;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import com.mojang.blaze3d.platform.InputConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileReader;
import java.io.FileWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class SlotLockingConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("peterutils-slot-locking");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static SlotLockingConfig instance;

    public boolean bindSlot = true;
    public boolean lockItem = true;
    public boolean hotbarStars = true;
    public int starRgb = 0xFFD83D;
    public int bindSlotKeyCode = InputConstants.KEY_L;
    public int lockItemKeyCode = InputConstants.KEY_L;
    /** 0 = always on, 1 = boxes with hover line, 2 = hover only. */
    public int bindRenderMode = 1;
    public Set<String> lockedUuids = new HashSet<>();
    public List<BoundSlot> boundSlots = new ArrayList<>();

    public record BoundSlot(int hotbar, int inventory) { }

    public static SlotLockingConfig get() {
        if (instance == null) instance = load();
        return instance;
    }

    private static Path configFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("peterutils-slot-locking.json");
    }

    private static SlotLockingConfig load() {
        Path file = configFile();
        if (file.toFile().exists()) {
            try (Reader reader = new FileReader(file.toFile())) {
                SlotLockingConfig value = read(reader);
                if (value != null) return value;
            } catch (Exception e) {
                LOGGER.error("Failed to load slot-locking config", e);
            }
        }
        SlotLockingConfig value = new SlotLockingConfig();
        value.save();
        return value;
    }

    static SlotLockingConfig read(Reader reader) {
        SlotLockingConfig config = GSON.fromJson(reader, SlotLockingConfig.class);
        if (config != null) config.normalize();
        return config;
    }

    private void normalize() {
        if (lockedUuids == null) lockedUuids = new HashSet<>();
        if (boundSlots == null) boundSlots = new ArrayList<>();
        lockedUuids.remove(null);
        boundSlots.removeIf(pair -> pair == null || pair.hotbar() < 0 || pair.hotbar() > 8
            || pair.inventory() < 9 || pair.inventory() > 40);
    }

    public void save() {
        normalize();
        try (Writer writer = new FileWriter(configFile().toFile())) {
            GSON.toJson(this, writer);
        } catch (Exception e) {
            LOGGER.error("Failed to save slot-locking config", e);
        }
    }
}
