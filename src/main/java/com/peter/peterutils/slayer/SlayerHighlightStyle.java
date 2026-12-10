package com.peter.peterutils.slayer;

import java.util.List;

/** Shared box modes for slayer highlights; these never use entity glow. */
public enum SlayerHighlightStyle {
    OUTLINE("Outline", true, false), FILLED("Filled", false, true), BOTH("Both", true, true);

    public static final List<String> LABELS = List.of("Outline", "Filled", "Both");
    public final String label;
    public final boolean outline;
    public final boolean filled;

    SlayerHighlightStyle(String label, boolean outline, boolean filled) {
        this.label = label;
        this.outline = outline;
        this.filled = filled;
    }

    public static SlayerHighlightStyle from(String label) {
        for (var style : values()) if (style.label.equals(label)) return style;
        return OUTLINE;
    }

    public static int fillColor(int rgb, double opacity) {
        double percent = Double.isFinite(opacity) ? Math.clamp(opacity, 0, 100) : 25;
        return ((int) Math.round(percent * 255 / 100) << 24) | (rgb & 0xFFFFFF);
    }
}
