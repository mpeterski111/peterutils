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
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-slot-locking.json");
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

    private static SlotLockingConfig load() {
        if (FILE.toFile().exists()) {
            try (Reader reader = new FileReader(FILE.toFile())) {
                SlotLockingConfig value = GSON.fromJson(reader, SlotLockingConfig.class);
                if (value != null) {
                    if (value.lockedUuids == null) value.lockedUuids = new HashSet<>();
                    if (value.boundSlots == null) value.boundSlots = new ArrayList<>();
                    return value;
                }
            } catch (Exception e) {
                LOGGER.error("Failed to load slot-locking config", e);
            }
        }
        SlotLockingConfig value = new SlotLockingConfig();
        value.save();
        return value;
    }

    public void save() {
        try (Writer writer = new FileWriter(FILE.toFile())) {
            GSON.toJson(this, writer);
        } catch (Exception e) {
            LOGGER.error("Failed to save slot-locking config", e);
        }
    }
}
