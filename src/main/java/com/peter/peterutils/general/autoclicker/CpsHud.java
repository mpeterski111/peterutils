package com.peter.peterutils.general.autoclicker;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Shared CPS counter layout for the game HUD and position editor. */
public final class CpsHud {
    private CpsHud() { }

    public static String previewText(CpsCounterConfig config, int cps) {
        AutoclickerConfig.CpsCounterStyle style = config.cpsCounterStyle;
        if (style == AutoclickerConfig.CpsCounterStyle.OFF) {
            style = AutoclickerConfig.CpsCounterStyle.CPS_PREFIX;
        }
        return style.format(cps);
    }

    public static int width(Font font, String text) { return font.width(text) + 6; }
    public static int height() { return 13; }
    public static float scale() { return Math.max(0.5f, Math.min(3f, CpsCounterConfig.get().hudScale)); }
    public static int scaledWidth(Font font, String text) { return (int) Math.ceil(width(font, text) * scale()); }
    public static int scaledHeight() { return (int) Math.ceil(height() * scale()); }
    public static int clampY(int y, int screenHeight, int hudHeight) {
        return Math.max(0, Math.min(y, Math.max(0, screenHeight - hudHeight)));
    }

    public static int clampX(int x, int screenWidth, int hudWidth) {
        return Math.max(0, Math.min(x, Math.max(0, screenWidth - hudWidth)));
    }

    public static int clampY(int y, int screenHeight) {
        return Math.max(0, Math.min(y, Math.max(0, screenHeight - height())));
    }

    public static void draw(GuiGraphicsExtractor graphics, Font font, CpsCounterConfig config,
                            String text, int x, int y) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale(), scale());
        x = 0;
        y = 0;
        int alpha = Math.round(255 * (100 - config.cpsBackgroundTransparency) / 100.0f);
        if (alpha > 0) {
            graphics.fill(x, y, x + width(font, text), y + height(), (alpha << 24) | 0x101010);
        }
        graphics.text(font, text, x + 3, y + 3, 0xFF000000 | config.cpsTextRgb, true);
        graphics.pose().popMatrix();
    }
}

