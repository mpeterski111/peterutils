package com.carnage.modernui.core;

/** Optional module artwork hook. The default draws a two-letter glyph badge. */
public interface IconProvider {
   void draw(GuiRenderer renderer, GuiModule module, float x, float y, float size, int color);
}
