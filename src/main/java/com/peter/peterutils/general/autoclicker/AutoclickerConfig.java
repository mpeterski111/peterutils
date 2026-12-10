package com.peter.peterutils.general.autoclicker;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.Path;
import java.util.concurrent.ThreadLocalRandom;

public class AutoclickerConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Enables click pulses while the attack button is held. */
    public boolean enabled = false;

    /** Raw GLFW key code for the toggle keybind. -1 = unbound. */
    public int toggleKeyCode = -1;

    /** Legacy fixed CPS value, retained so existing configs can migrate. */
    public int cps = 10;

    /** Inclusive randomized CPS range while enabled and the mouse is held. */
    public double minCps = 10;
    public double maxCps = 10;
    /** Legacy setting; attacks now always require held input. */
    public boolean holdToClick = true;
    public boolean leftClickEnabled = true;
    public boolean rightClickEnabled;
    public double rightMinCps = 10;
    public double rightMaxCps = 12;
    public int leftHoldKey = -100;
    public int rightHoldKey = -101;
    public int leftModifiers;
    public int rightModifiers;
    public boolean stopOnSwap;
    public boolean stopWhileSneaking;
    public boolean favouriteItems;
    public boolean blockDungeonBreaker = true;
    public java.util.List<String> favouriteItemsLeft = new java.util.ArrayList<>();
    public java.util.List<String> favouriteItemsRight = new java.util.ArrayList<>();
    // Saved legacy options remain readable; the Quoi-style engine uses the controls above.
    public boolean triggerMode;
    public boolean breakBlocks = true;
    public int minBreakDelayMs;
    public int maxBreakDelayMs;
    public boolean breakBlocksWhitelist;
    public String blockWhitelist = "minecraft:stone, minecraft:cobblestone";
    public boolean jitter;
    public double jitterStrength = 0.25;
    public boolean limitItems;
    public String itemWhitelist = "minecraft:diamond_sword, minecraft:iron_sword, minecraft:netherite_sword, minecraft:diamond_axe";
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

    private static Path configFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("autoclicker.json");
    }

    public static AutoclickerConfig load() {
        File file = configFile().toFile();
        if (file.exists()) {
            try (Reader r = new FileReader(file)) {
                AutoclickerConfig cfg = read(r);
                if (cfg != null) return cfg;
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
        try (Writer w = new FileWriter(configFile().toFile())) {
            GSON.toJson(this, w);
        } catch (Exception e) {
            AutoclickerMod.LOGGER.error("[Autoclicker] Failed to save config", e);
        }
    }

    static AutoclickerConfig read(Reader reader) {
        var json = JsonParser.parseReader(reader);
        if (json.isJsonNull()) return null;
        var object = json.getAsJsonObject();
        AutoclickerConfig config = GSON.fromJson(object, AutoclickerConfig.class);
        // Gson runs field initializers, so missing range fields retain the new
        // defaults rather than zero. Inspect the saved fields to detect legacy data.
        if ((!object.has("minCps") && !object.has("maxCps")) || (config.minCps <= 0 && config.maxCps <= 0)) {
            config.minCps = config.cps;
            config.maxCps = config.cps;
        }
        if (!object.has("cpsCounterStyle")) config.cpsCounterStyle = null;
        if (!object.has("favouriteItems") && config.limitItems) {
            config.favouriteItems = true;
            if (config.itemWhitelist != null) config.favouriteItemsLeft = new java.util.ArrayList<>(
                java.util.Arrays.stream(config.itemWhitelist.split("[,;\\s]+"))
                    .filter(item -> !item.isBlank()).map(item -> item.toLowerCase(java.util.Locale.ROOT))
                    .map(item -> item.contains(":") ? item : "minecraft:" + item).distinct().toList());
        }
        config.normalizeRange();
        return config;
    }

    public void normalizeRange() {
        holdToClick = true;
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
        minCps = Double.isFinite(minCps) ? Math.clamp(minCps, 1, 20) : 10;
        maxCps = Double.isFinite(maxCps) ? Math.clamp(maxCps, 1, 20) : minCps;
        if (minCps > maxCps) {
            double swap = minCps;
            minCps = maxCps;
            maxCps = swap;
        }
        cps = (int) Math.round(minCps);
        minBreakDelayMs = Math.clamp(minBreakDelayMs, 0, 1000);
        maxBreakDelayMs = Math.clamp(maxBreakDelayMs, minBreakDelayMs, 1000);
        jitterStrength = Double.isFinite(jitterStrength) ? Math.clamp(jitterStrength, 0, 1.5) : 0.25;
        if (blockWhitelist == null) blockWhitelist = "";
        if (itemWhitelist == null) itemWhitelist = "";
        rightMinCps = Double.isFinite(rightMinCps) ? Math.clamp(rightMinCps, 1, 20) : 10;
        rightMaxCps = Double.isFinite(rightMaxCps) ? Math.clamp(rightMaxCps, 1, 20) : rightMinCps;
        if (rightMinCps > rightMaxCps) {
            double swap = rightMinCps;
            rightMinCps = rightMaxCps;
            rightMaxCps = swap;
        }
        leftModifiers &= 7;
        rightModifiers &= 7;
        favouriteItemsLeft = cleanItems(favouriteItemsLeft);
        favouriteItemsRight = cleanItems(favouriteItemsRight);
    }

    private static java.util.List<String> cleanItems(java.util.List<String> entries) {
        var clean = new java.util.ArrayList<String>();
        if (entries != null) for (String item : entries) {
            if (item != null && !item.isBlank() && !clean.contains(item.trim())) clean.add(item.trim());
        }
        return clean;
    }

    public java.util.List<String> favourites(boolean left) {
        return left ? favouriteItemsLeft : favouriteItemsRight;
    }

    public long clickDelayMs(boolean left) {
        double low = left ? minCps : rightMinCps;
        double high = left ? maxCps : rightMaxCps;
        low = Double.isFinite(low) ? Math.clamp(low, 1, 20) : 10;
        high = Double.isFinite(high) ? Math.clamp(high, low, 20) : low;
        long minimum = (long) (1000 / high);
        long maximum = (long) (1000 / low);
        return minimum >= maximum ? minimum : ThreadLocalRandom.current().nextLong(minimum, maximum);
    }

    public double randomCps() {
        normalizeRange();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double low = minCps;
        double high = maxCps;

        // Widen the selected range by a randomly chosen amount each tick.
        // Extra+ has a wider spread and reaches outside the range more often.
        if (mode == RandomizationMode.EXTRA && random.nextInt(100) < 55) {
            low = Math.max(1, minCps - random.nextInt(1, 3));
            high = Math.min(20, maxCps + random.nextInt(1, 3));
        } else if (mode == RandomizationMode.EXTRA_PLUS && random.nextInt(100) < 80) {
            low = Math.max(1, minCps - random.nextInt(1, 5));
            high = Math.min(20, maxCps + random.nextInt(1, 5));
        }

        return low == high ? low : random.nextDouble(low, high);
    }

    /** Milliseconds between pulses at a randomized CPS in the configured range. */
    public long intervalMillis() {
        return Math.round(1000.0 / randomCps());
    }

    public int randomBreakDelayMs() {
        int low = Math.clamp(minBreakDelayMs, 0, 1000);
        int high = Math.clamp(maxBreakDelayMs, low, 1000);
        return low == high ? low : ThreadLocalRandom.current().nextInt(low, high + 1);
    }

    public static boolean listed(String entries, String id) {
        if (entries == null || id == null) return false;
        for (String entry : entries.toLowerCase(java.util.Locale.ROOT).split("[,;\\s]+")) {
            if (!entry.isEmpty() && (entry.contains(":") ? entry : "minecraft:" + entry).equals(id)) return true;
        }
        return false;
    }
}
