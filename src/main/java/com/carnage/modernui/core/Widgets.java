package com.carnage.modernui.core;

import com.carnage.modernui.themes.Theme;

/** Reusable widget drawing for the exported Modern GUI. */
public final class Widgets {
   private Widgets() {
   }

   /** Same switch proportions and knob treatment as the source Modern GUI. */
   public static void toggle(GuiRenderer renderer, float x, float y, float width, float height,
                             boolean enabled, int onColor, int offColor) {
      renderer.roundedRect(x, y, width, height, height / 2.0F, enabled ? onColor : offColor);
      float radius = height / 2.0F - 1.0F;
      float knobX = enabled ? x + width - radius - 1.5F : x + radius + 1.5F;
      renderer.circle(knobX, y + height / 2.0F, radius, enabled ? 0xFFFFFFFF : 0xFF6C6C7A);
   }

   /** Rounded icon plate plus the adapter's icon provider. */
   public static void icon(GuiRenderer renderer, IconProvider provider, GuiModule module,
                           float x, float y, float size, int color) {
      renderer.roundedRect(x, y, size, size, size * 0.24F, color & 0x22FFFFFF);
      (provider == null ? GlyphIconProvider.INSTANCE : provider)
         .draw(renderer, module, x + size * 0.14F, y + size * 0.14F, size * 0.72F, color);
   }

   public static void badge(GuiRenderer renderer, float x, float y, float size, String glyph, int color) {
      renderer.roundedRect(x, y, size, size, size * 0.28F, color & 0x33FFFFFF);
      String text = glyph == null ? "?" : glyph;
      float textX = x + (size - renderer.textWidth(text)) / 2.0F;
      float textY = y + (size - renderer.textHeight()) / 2.0F;
      renderer.text(text, textX, textY, color);
   }

   public static void trimmed(GuiRenderer renderer, String text, float x, float y,
                              float maxWidth, int color) {
      renderer.text(renderer.trim(text == null ? "" : text, maxWidth), x, y, color);
   }

   public static void centered(GuiRenderer renderer, String text, float x, float y,
                               float width, int color) {
      String value = text == null ? "" : text;
      renderer.text(value, x + (width - renderer.textWidth(value)) / 2.0F, y, color);
   }

   public static void button(GuiRenderer renderer, float x, float y, float width, float height,
                             String label, int background, int color) {
      renderer.roundedRect(x, y, width, height, 3.0F, background);
      centered(renderer, label, x, y + (height - renderer.textHeight()) / 2.0F, width, color);
   }

   public static void scrollbar(GuiRenderer renderer, float x, float y, float width, float height,
                                float scroll, float maxScroll, Theme theme) {
      if (maxScroll <= 0.0F) {
         return;
      }

      renderer.roundedRect(x, y, width, height, width / 2.0F, theme.row);
      float ratio = Math.max(0.12F, Math.min(1.0F, height / (height + maxScroll)));
      float thumb = Math.max(12.0F, height * ratio);
      float progress = maxScroll <= 0.0F ? 0.0F : scroll / maxScroll;
      renderer.roundedRect(x, y + (height - thumb) * progress, width, thumb, width / 2.0F, theme.accent);
   }

   public static void tooltip(GuiRenderer renderer, String text, float mouseX, float mouseY,
                              float virtualWidth, float virtualHeight, Theme theme) {
      if (text == null || text.isEmpty()) {
         return;
      }

      float width = Math.min(virtualWidth - 16.0F, renderer.textWidth(text) + 10.0F);
      float height = renderer.textHeight() + 6.0F;
      float x = Math.max(4.0F, Math.min(virtualWidth - width - 4.0F, mouseX + 8.0F));
      float y = Math.max(4.0F, Math.min(virtualHeight - height - 4.0F, mouseY + 9.0F));
      renderer.roundedRect(x, y, width, height, 3.0F, 0xF0101014);
      renderer.roundedRect(x, y, 2.0F, height, 1.0F, theme.accent);
      renderer.text(renderer.trim(text, width - 10.0F), x + 5.0F, y + 3.0F, theme.text);
   }
}
