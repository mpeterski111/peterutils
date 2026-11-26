package com.carnage.modernui;

import com.carnage.modernui.core.*;
import com.carnage.modernui.screens.SettingsScreen;
import com.carnage.modernui.themes.Theme;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Renders the real portable settings screen with the Minecraft bitmap atlas, without launching the game. */
final class SettingsPreview extends SettingsLayoutChecks.Renderer {
    private final BufferedImage image = new BufferedImage(1440, 1080, BufferedImage.TYPE_INT_ARGB);
    private final BufferedImage atlas;
    private final Graphics2D graphics = image.createGraphics();
    private final java.util.Deque<Shape> clips = new java.util.LinkedList<>();

    private SettingsPreview(String atlasPath) throws Exception {
        super(9);
        atlas = ImageIO.read(Path.of(atlasPath).toFile());
        graphics.scale(2, 2);
    }

    static void write(String atlasPath, String destination) throws Exception {
        SettingsPreview renderer = new SettingsPreview(atlasPath);
        var host = new SettingsLayoutChecks.Host(720, 540, renderer);
        GuiModule module = new GuiModule("etherwarp", "Etherwarp Helper", "Customize the normal AOTV teleport sound.", "General", "EH", 0xFF4FA8E8, false, () -> true, value -> {}, null);
        module.add(new GuiSetting.Text("sound", "Sound ID", false, 128, () -> "minecraft:block.note_block.pling", value -> {}));
        module.add(new GuiSetting.Number("volume", "Volume", 0, 200, true, "%", () -> 100, value -> {}));
        module.add(new GuiSetting.Number("pitch", "Pitch", 50, 200, true, "%", () -> 100, value -> {}));
        module.add(new GuiSetting.Action("preview", "Preview Sound", () -> {}));
        SettingsScreen screen = new SettingsScreen(host, module);
        screen.init(); host.draw(screen);
        ImageIO.write(renderer.image, "png", Path.of(destination).toFile());
        renderer.graphics.dispose();
    }

    @Override public void background(Theme theme) {
        graphics.setColor(new Color(0xFF0A0A0E, true)); graphics.fillRect(0, 0, 720, 540);
    }
    @Override public void roundedRect(float x, float y, float w, float h, float radius, int color) {
        graphics.setColor(new Color(color, true));
        graphics.fill(new RoundRectangle2D.Float(x, y, w, h, radius * 2, radius * 2));
    }
    @Override public void circle(float x, float y, float r, int color) { roundedRect(x - r, y - r, r * 2, r * 2, r, color); }
    @Override public void scaledText(String text, float x, float y, float scale, int color) {
        var transform = graphics.getTransform();
        graphics.translate(x, y); graphics.scale(scale, scale);
        text(text, 0, 0, color);
        graphics.setTransform(transform);
    }
    private int glyphWidth(char ch) {
        if (ch == ' ') return 3;
        int cell = atlas.getWidth() / 16;
        int startX = (ch % 16) * cell, startY = (ch / 16) * cell;
        for (int x = cell - 1; x >= 0; x--) for (int y = 0; y < cell; y++)
            if ((atlas.getRGB(startX + x, startY + y) >>> 24) > 0) return Math.round((x + 1) * 8f / cell);
        return 0;
    }
    @Override public int textWidth(String text) {
        int width = 0; for (char ch : text.toCharArray()) if (ch < 256) width += glyphWidth(ch) + 1;
        return width;
    }
    @Override public void text(String text, float x, float y, int argb) {
        int cell = atlas.getWidth() / 16;
        for (char ch : text.toCharArray()) {
            if (ch >= 256) continue;
            BufferedImage glyph = new BufferedImage(cell, cell, BufferedImage.TYPE_INT_ARGB);
            for (int gx = 0; gx < cell; gx++) for (int gy = 0; gy < cell; gy++) {
                int alpha = atlas.getRGB(ch % 16 * cell + gx, ch / 16 * cell + gy) >>> 24;
                glyph.setRGB(gx, gy, (alpha * (argb >>> 24) / 255 << 24) | argb & 0xFFFFFF);
            }
            graphics.drawImage(glyph, Math.round(x), Math.round(y), 8, 8, null);
            x += glyphWidth(ch) + 1;
        }
    }
    @Override public void pushClip(float x, float y, float w, float h) {
        clips.push(graphics.getClip()); graphics.clip(new Rectangle.Float(x, y, w, h));
    }
    @Override public void popClip() { graphics.setClip(clips.pop()); }
}
