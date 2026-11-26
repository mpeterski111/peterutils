package com.peter.peterutils;

import com.peter.peterutils.general.autoclicker.AutoclickerConfig;
import com.peter.peterutils.general.autoclicker.CpsCounterConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Hue strip and saturation/brightness square for the CPS HUD text. */
public class CpsColorPickerScreen extends CopyableScreen {
    private static final int SIZE = 150;
    private static final int STRIP_W = 16;
    private final Screen parent;
    private final java.util.function.IntSupplier color;
    private final java.util.function.IntConsumer setColor;
    private final Runnable save;
    private float hue;
    private float saturation;
    private float brightness;
    private boolean draggingSquare;
    private boolean draggingHue;

    public CpsColorPickerScreen(Screen parent) {
        this(parent, "CPS Text Color", () -> CpsCounterConfig.get().cpsTextRgb,
            rgb -> CpsCounterConfig.get().cpsTextRgb = rgb, () -> CpsCounterConfig.get().save());
    }

    public CpsColorPickerScreen(Screen parent, String title, java.util.function.IntSupplier color,
                                java.util.function.IntConsumer setColor, Runnable save) {
        super(Component.literal(title));
        this.color = color;
        this.setColor = setColor;
        this.save = save;
        this.parent = parent;
        int rgb = color.getAsInt();
        float[] hsv = java.awt.Color.RGBtoHSB((rgb >> 16) & 255,
            (rgb >> 8) & 255, rgb & 255, null);
        hue = hsv[0];
        saturation = hsv[1];
        brightness = hsv[2];
    }

    private int squareX() { return (width - SIZE - STRIP_W - 12) / 2; }
    private int squareY() { return Math.max(38, (height - SIZE) / 2); }
    private int hueX() { return squareX() + SIZE + 12; }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0xD9101018);
        int x = squareX(), y = squareY();
        g.centeredText(font, getTitle(), width / 2, y - 27, 0xFFFFFFFF);
        for (int row = 0; row < SIZE; row += 3) {
            float value = 1f - row / (float) (SIZE - 1);
            for (int col = 0; col < SIZE; col += 3) {
                float sat = col / (float) (SIZE - 1);
                g.fill(x + col, y + row, x + col + 3, y + row + 3,
                    0xFF000000 | (java.awt.Color.HSBtoRGB(hue, sat, value) & 0xFFFFFF));
            }
            float stripHue = row / (float) (SIZE - 1);
            g.fill(hueX(), y + row, hueX() + STRIP_W, y + row + 3,
                0xFF000000 | (java.awt.Color.HSBtoRGB(stripHue, 1f, 1f) & 0xFFFFFF));
        }
        int markerX = x + Math.round(saturation * (SIZE - 1));
        int markerY = y + Math.round((1f - brightness) * (SIZE - 1));
        g.outline(markerX - 3, markerY - 3, 7, 7, 0xFFFFFFFF);
        g.outline(hueX() - 2, y + Math.round(hue * (SIZE - 1)) - 2,
            STRIP_W + 4, 5, 0xFFFFFFFF);
        int rgb = color.getAsInt();
        g.fill(x, y + SIZE + 12, x + 30, y + SIZE + 25, 0xFF000000 | rgb);
        g.text(font, String.format("#%06X", rgb), x + 38, y + SIZE + 14, 0xFFFFFFFF, false);
        g.text(font, "Drag to choose a color. Esc to return.", x, y + SIZE + 34, 0xFFC5C5C5, false);
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (MinecraftVersionCompat.portableMouseButton(event.button()) == 1
            && event.x() >= squareX() && event.x() <= hueX() + STRIP_W
            && event.y() >= squareY() + SIZE + 10 && event.y() <= squareY() + SIZE + 28)
            return copyText(String.format("#%06X", color.getAsInt() & 0xFFFFFF));
        if (MinecraftVersionCompat.portableMouseButton(event.button()) != 0) return super.mouseClicked(event, doubleClick);
        int x = squareX(), y = squareY();
        draggingSquare = event.x() >= x && event.x() < x + SIZE && event.y() >= y && event.y() < y + SIZE;
        draggingHue = event.x() >= hueX() && event.x() < hueX() + STRIP_W && event.y() >= y && event.y() < y + SIZE;
        if (draggingSquare || draggingHue) {
            updateColor(event.x(), event.y());
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (draggingSquare || draggingHue) {
            updateColor(event.x(), event.y());
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (MinecraftVersionCompat.portableMouseButton(event.button()) == 0 && (draggingSquare || draggingHue)) {
            draggingSquare = false;
            draggingHue = false;
            save.run();
            return true;
        }
        return super.mouseReleased(event);
    }

    private void updateColor(double mouseX, double mouseY) {
        if (draggingSquare) {
            saturation = clamp((float) ((mouseX - squareX()) / (SIZE - 1)));
            brightness = 1f - clamp((float) ((mouseY - squareY()) / (SIZE - 1)));
        }
        if (draggingHue) hue = clamp((float) ((mouseY - squareY()) / (SIZE - 1)));
        setColor.accept(java.awt.Color.HSBtoRGB(hue, saturation, brightness) & 0xFFFFFF);
    }

    private static float clamp(float value) { return Math.max(0f, Math.min(1f, value)); }

    @Override public void onClose() {
        save.run();
        MinecraftGuiAccess.setScreen(minecraft, parent);
    }

    @Override public boolean isPauseScreen() { return false; }
}


