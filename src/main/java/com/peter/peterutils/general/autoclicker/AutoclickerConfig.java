package com.peter.peterutils.general.autoclicker;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.Path;
import java.util.concurrent.ThreadLocalRandom;

public class AutoclickerConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("autoclicker.json");

    /** Whether the toggle is currently on. While false, left-click is fully suppressed. */
    public boolean enabled = false;

    /** Raw GLFW key code for the toggle keybind. -1 = unbound. */
    public int toggleKeyCode = -1;

    /** Legacy fixed CPS value, retained so existing configs can migrate. */
    public int cps = 10;

    /** Inclusive randomized CPS range while enabled and the mouse is held. */
    public int minCps = 10;
    public int maxCps = 10;
    public RandomizationMode mode = RandomizationMode.NORMAL;
    /** Legacy toggle retained so older config files migrate cleanly. */
    public boolean showCpsCounter = false;
    public CpsCounterStyle cpsCounterStyle = CpsCounterStyle.OFF;
    /** 0 = opaque background, 100 = no background. */
    public int cpsBackgroundTransparency = 31;
    public CpsTextColor cpsTextColor = CpsTextColor.PURPLE;
    /** Opaque RGB color for the CPS counter; null migrates older preset-only configs. */
    public Integer cpsTextRgb = null;
    public int cpsHudX = 3;
    public float hudScale = 1f;
    public int cpsHudY = 3;

    public enum CpsTextColor {
        PURPLE("Purple", 0xFFA78BFA),
        WHITE("White", 0xFFFFFFFF),
        RED("Red", 0xFFFF6B6B),
        GOLD("Gold", 0xFFFFD166),
        GREEN("Green", 0xFF80ED99),
        CYAN("Cyan", 0xFF67E8F9);

        private final String label;
        private final int argb;

        CpsTextColor(String label, int argb) {
            this.label = label;
            this.argb = argb;
        }

        public String label() { return label; }
        public int argb() { return argb; }
        public CpsTextColor next() { return values()[(ordinal() + 1) % values().length]; }
    }

    public enum CpsCounterStyle {
        OFF("Off"),
        NUMBER_CPS("0 CPS"),
        NUMBER_ONLY("0"),
        CPS_PREFIX("CPS: 0");

        private final String example;

        CpsCounterStyle(String example) {
            this.example = example;
        }

        public String example() {
            return example;
        }

        public CpsCounterStyle next() {
            CpsCounterStyle[] values = values();
            return values[(ordinal() + 1) % values.length];
        }

        public String format(int cps) {
            return switch (this) {
                case NUMBER_CPS -> cps + " CPS";
                case NUMBER_ONLY -> String.valueOf(cps);
                case CPS_PREFIX -> "CPS: " + cps;
                case OFF -> "";
            };
        }
    }

    public enum RandomizationMode {
        NORMAL("Normal"),
        EXTRA("Extra"),
        EXTRA_PLUS("Extra+");

        private final String displayName;

        RandomizationMode(String displayName) {
            this.displayName = displayName;
        }

        public String displayName() {
            return displayName;
        }

        public RandomizationMode next() {
            RandomizationMode[] values = values();
            return values[(ordinal() + 1) % values.length];
        }
    }

    private static AutoclickerConfig INSTANCE;

    public static AutoclickerConfig get() {
        if (INSTANCE == null) INSTANCE = load();
        return INSTANCE;
    }

    public static AutoclickerConfig load() {
        File file = CONFIG_FILE.toFile();
        if (file.exists()) {
            try (Reader r = new FileReader(file)) {
                AutoclickerConfig cfg = GSON.fromJson(r, AutoclickerConfig.class);
                if (cfg != null) {
                    // Older config files only contain "cps". Gson leaves new
                    // primitive fields at zero, so migrate them automatically.
                    if (cfg.minCps <= 0 && cfg.maxCps <= 0) {
                        int oldCps = Math.max(1, Math.min(20, cfg.cps));
                        cfg.minCps = oldCps;
                        cfg.maxCps = oldCps;
                    }
                    cfg.normalizeRange();
                    return cfg;
                }
            } catch (Exception e) {
                AutoclickerMod.LOGGER.error("[Autoclicker] Failed to load config", e);
            }
        }
        AutoclickerConfig defaults = new AutoclickerConfig();
        defaults.save();
        return defaults;
    }

    public void save() {
        normalizeRange();
        try (Writer w = new FileWriter(CONFIG_FILE.toFile())) {
            GSON.toJson(this, w);
        } catch (Exception e) {
            AutoclickerMod.LOGGER.error("[Autoclicker] Failed to save config", e);
        }
    }

    public void normalizeRange() {
        if (mode == null) mode = RandomizationMode.NORMAL;
        if (cpsCounterStyle == null) {
            cpsCounterStyle = showCpsCounter ? CpsCounterStyle.CPS_PREFIX : CpsCounterStyle.OFF;
        }
        showCpsCounter = cpsCounterStyle != CpsCounterStyle.OFF;
        if (cpsTextColor == null) cpsTextColor = CpsTextColor.PURPLE;
        if (cpsTextRgb == null) cpsTextRgb = cpsTextColor.argb() & 0xFFFFFF;
        cpsTextRgb &= 0xFFFFFF;
        cpsBackgroundTransparency = Math.max(0, Math.min(100, cpsBackgroundTransparency));
        cpsHudX = Math.max(0, cpsHudX);
        cpsHudY = Math.max(0, cpsHudY);
        minCps = Math.max(1, Math.min(20, minCps));
        maxCps = Math.max(1, Math.min(20, maxCps));
        if (minCps > maxCps) {
            int swap = minCps;
            minCps = maxCps;
            maxCps = swap;
        }
        cps = minCps;
    }

    public int randomCps() {
        normalizeRange();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int low = minCps;
        int high = maxCps;

        // Widen the selected range by a randomly chosen amount each tick.
        // Extra+ has a wider spread and reaches outside the range more often.
        if (mode == RandomizationMode.EXTRA && random.nextInt(100) < 55) {
            low = Math.max(1, minCps - random.nextInt(1, 3));
            high = Math.min(20, maxCps + random.nextInt(1, 3));
        } else if (mode == RandomizationMode.EXTRA_PLUS && random.nextInt(100) < 80) {
            low = Math.max(1, minCps - random.nextInt(1, 5));
            high = Math.min(20, maxCps + random.nextInt(1, 5));
        }

        return low == high ? low : random.nextInt(low, high + 1);
    }

    /** Milliseconds between pulses at a randomized CPS in the configured range. */
    public long intervalMillis() {
        return 1000L / randomCps();
    }
}
