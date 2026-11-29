package com.carnage.modernui;

import com.carnage.modernui.core.*;
import com.carnage.modernui.screens.SettingsScreen;
import com.carnage.modernui.themes.Theme;
import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Runs the shared settings renderer offscreen using its bundled smooth font. */
final class SettingsPreview extends SettingsLayoutChecks.Renderer {
    private final BufferedImage image = new BufferedImage(640, 480, BufferedImage.TYPE_INT_ARGB);
    private final Graphics2D graphics = image.createGraphics();
    private final java.util.Deque<Shape> clips = new java.util.LinkedList<>();
    private final Font typeface;
    private final FontRenderContext metrics = new FontRenderContext(null, true, true);
    private final int baseline;
    private final int height;

    private SettingsPreview(String fontPath) throws Exception {
        super(13);
        typeface = Font.createFont(Font.TRUETYPE_FONT, Path.of(fontPath).toFile()).deriveFont(13f);
        var bounds = typeface.createGlyphVector(metrics, "Ag").getPixelBounds(metrics, 0, 0);
        baseline = -bounds.y; height = bounds.height;
        graphics.scale(2, 2);
        graphics.setFont(typeface);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }

    static void write(String fontPath, String destination) throws Exception {
        SettingsPreview renderer = new SettingsPreview(fontPath);
        var host = new SettingsLayoutChecks.Host(320, 240, renderer);
        GuiModule module = new GuiModule("autoclicker", "Autoclicker", "", "General", false, () -> true, value -> {});
        module.add(new GuiSetting.Mode("mode", "Mode", java.util.List.of("Normal", "Extra", "Extra+"), () -> "Normal", value -> {}));
        module.add(new GuiSetting.Number("min", "Min CPS", 1, 20, true, " CPS", () -> 17, value -> {}));
        module.add(new GuiSetting.Number("max", "Max CPS", 1, 20, true, " CPS", () -> 18, value -> {}));
        module.add(new GuiSetting.Keybind("bind", "Keybind", () -> com.carnage.modernui.input.Keybinds.NONE, value -> {}));
        SettingsScreen screen = new SettingsScreen(host, module);
        screen.init(); host.draw(screen);
        ImageIO.write(renderer.image, "png", Path.of(destination).toFile());
        renderer.graphics.dispose();
        writeToggles(fontPath, destination.replace(".png", "-toggles.png"));
    }

    private static void writeToggles(String fontPath, String destination) throws Exception {
        SettingsPreview renderer = new SettingsPreview(fontPath);
        var host = new SettingsLayoutChecks.Host(320, 240, renderer);
        GuiModule module = new GuiModule("terminal-times", "Terminal Times", "", "Floor 7", false, () -> true, value -> {});
        module.add(new GuiSetting.Toggle("solve", "Solve time", () -> true, value -> {}));
        module.add(new GuiSetting.Toggle("splits", "Splits", () -> true, value -> {}));
        module.add(new GuiSetting.Toggle("players", "Players", () -> false, value -> {}));
        module.add(new GuiSetting.Toggle("label", "Show Total label", () -> true, value -> {}));
        module.add(new GuiSetting.Color("color", "Split Color", () -> 0xFFFFAA00, value -> {}));
        module.add(new GuiSetting.Action("reset", "Reset PBs", () -> {}));
        SettingsScreen screen = new SettingsScreen(host, module);
        screen.init(); host.draw(screen);
        ImageIO.write(renderer.image, "png", Path.of(destination).toFile());
        renderer.graphics.dispose();
    }

    @Override public void background(Theme theme) {
        graphics.setColor(new Color(0xFF0A0A0E, true)); graphics.fillRect(0, 0, 320, 240);
    }
    @Override public void roundedRect(float x, float y, float w, float h, float radius, int color) {
        graphics.setColor(new Color(color, true));
        graphics.fill(new RoundRectangle2D.Float(x, y, w, h, radius * 2, radius * 2));
    }
    @Override public void circle(float x, float y, float radius, int color) { roundedRect(x - radius, y - radius, radius * 2, radius * 2, radius, color); }
    @Override public void scaledText(String text, float x, float y, float scale, int color) {
        var transform = graphics.getTransform();
        graphics.translate(x, y); graphics.scale(scale, scale);
        text(text, 0, 0, color);
        graphics.setTransform(transform);
    }
    @Override public int textWidth(String text) { return (int)Math.ceil(typeface.getStringBounds(text, metrics).getWidth()); }
    @Override public float textHeight() { return height; }
    @Override public void text(String text, float x, float y, int argb) {
        graphics.setColor(new Color(argb, true)); graphics.drawString(text, x, y + baseline);
    }
    @Override public void pushClip(float x, float y, float w, float h) {
        clips.push(graphics.getClip()); graphics.clip(new Rectangle.Float(x, y, w, h));
    }
    @Override public void popClip() { graphics.setClip(clips.pop()); }
}
