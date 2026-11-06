package com.carnage.modernui.core;

/** Text-badge icon provider; matches the original fallback glyph treatment. */
public final class GlyphIconProvider implements IconProvider {
   public static final GlyphIconProvider INSTANCE = new GlyphIconProvider();

   private GlyphIconProvider() {
   }

   public void draw(GuiRenderer renderer, GuiModule module, float x, float y, float size, int color) {
      String glyph = module == null ? "?" : module.glyph();
      int width = renderer.textWidth(glyph);
      float textX = x + (size - width) / 2.0F;
      float textY = y + (size - renderer.textHeight()) / 2.0F;
      renderer.text(glyph, textX, textY, color);
   }
}
