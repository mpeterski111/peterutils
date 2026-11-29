package com.peter.peterutils;

import com.carnage.modernui.core.GuiRenderer;
import com.carnage.modernui.core.GuiViewport;
import com.carnage.modernui.core.CopyableText;
import com.carnage.modernui.core.SettingsTypeface;
import com.carnage.modernui.themes.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;

/** Draws virtual GUI coordinates through Minecraft's GUI extractor. */
final class PeterUtilsGuiRenderer implements GuiRenderer {
    private final GuiGraphicsExtractor graphics;
    private final Font font;
    private final int width;
    private final int height;
    private final CopyableText copyableText = new CopyableText();
    private boolean settingsFont;
    private static final FontDescription SETTINGS_FONT = new FontDescription.Resource(Identifier.parse("peterutils:module_settings"));

    PeterUtilsGuiRenderer(GuiGraphicsExtractor graphics, Font font, int width, int height) {
        this.graphics = graphics;
        this.font = font;
        this.width = width;
        this.height = height;
    }

    @Override public void background(Theme theme) {
        graphics.fill(0, 0, width, height, theme.background);
    }

    @Override public void beginFrame(GuiViewport viewport) {
        copyableText.clear();
        graphics.pose().pushMatrix().scale(viewport.designScale);
    }

    @Override public void endFrame() { graphics.pose().popMatrix(); }

    @Override public void roundedRect(float x, float y, float width, float height, float radius, int argb) {
        int factor = settingsFont ? 2 : 1;
        int left = Math.round(x * factor), top = Math.round(y * factor);
        int right = Math.round((x + width) * factor), bottom = Math.round((y + height) * factor);
        int corner = Math.min(Math.round(radius * factor), Math.min(right - left, bottom - top) / 2);
        if (right <= left || bottom <= top) return;
        if (settingsFont) graphics.pose().pushMatrix().scale(0.5f);
        graphics.fill(left, top + corner, right, bottom - corner, argb);
        for (int row = 0; row < corner; row++) {
            double offset = corner - row - 0.5;
            int inset = (int) Math.round(corner - Math.sqrt(corner * corner - offset * offset));
            graphics.fill(left + inset, top + row, right - inset, top + row + 1, argb);
            graphics.fill(left + inset, bottom - row - 1, right - inset, bottom - row, argb);
        }
        if (settingsFont) graphics.pose().popMatrix();
    }

    @Override public void circle(float centerX, float centerY, float radius, int argb) {
        roundedRect(centerX - radius, centerY - radius, radius * 2, radius * 2, radius, argb);
    }

    @Override public void text(String value, float x, float y, int argb) {
        copyableText.add(value, x, y, textWidth(value), textHeight());
        // GlyphBitmap uses a baseline of seven; align the custom font from its measured ink bounds.
        if (settingsFont) graphics.text(font, styled(value), Math.round(x), Math.round(y + SettingsTypeface.BASELINE - 7), argb, false);
        else graphics.text(font, value, Math.round(x), Math.round(y), argb, false);
    }

    @Override public void settingsFont() { settingsFont = true; }

    private Component styled(String value) { return Component.literal(value).withStyle(style -> style.withFont(SETTINGS_FONT)); }

    @Override public void texture(String key, float x, float y, float width, float height, int tint) {
        // Sample the full texture using a normalized 1-by-1 source region.
        graphics.blit(RenderPipelines.GUI_TEXTURED, Identifier.parse(key), Math.round(x), Math.round(y),
            0, 0, Math.round(width), Math.round(height), 1, 1, 1, 1, tint);
    }

    @Override public void scaledText(String text, float x, float y, float scale, int argb) {
        copyableText.add(text, x, y, textWidth(text) * scale, textHeight() * scale);
        graphics.pose().pushMatrix().translate(x, y).scale(scale);
        if (settingsFont) graphics.text(font, styled(text), 0, SettingsTypeface.BASELINE - 7, argb, false);
        else graphics.text(font, text, 0, 0, argb, false);
        graphics.pose().popMatrix();
    }

    @Override public int textWidth(String value) { return settingsFont ? font.width(styled(value)) : font.width(value); }
    @Override public float textHeight() { return settingsFont ? SettingsTypeface.HEIGHT : font.lineHeight; }

    @Override public void pushClip(float x, float y, float width, float height) {
        copyableText.pushClip(x, y, width, height);
        // The extractor applies the pose and converts GUI coordinates to framebuffer pixels.
        graphics.enableScissor((int) Math.floor(x), (int) Math.floor(y),
            (int) Math.ceil(x + width), (int) Math.ceil(y + height));
    }

    @Override public void popClip() { copyableText.popClip(); graphics.disableScissor(); }

    String copyableTextAt(float x, float y) { return copyableText.at(x, y); }
}
