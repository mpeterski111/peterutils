package com.carnage.modernui.core;

import com.carnage.modernui.themes.Theme;

/**
 * Version-independent drawing contract.
 *
 * <p>All coordinates are virtual design units (the same units the Modern GUI
 * layout uses). A Minecraft bridge is responsible for applying
 * {@link GuiViewport#designScale} in {@link #beginFrame(GuiViewport)} and for
 * converting clip rectangles to framebuffer scissor pixels.</p>
 */
public interface GuiRenderer {
   void background(Theme theme);

   void beginFrame(GuiViewport viewport);

   void endFrame();

   void roundedRect(float x, float y, float width, float height, float radius, int argb);

   void circle(float centerX, float centerY, float radius, int argb);

   void text(String text, float x, float y, int argb);

   /** Selects the smooth typeface used only inside module settings. */
   default void settingsFont() { }

   default void scaledText(String text, float x, float y, float scale, int argb) {
      text(text, x, y, argb);
   }

   int textWidth(String text);

   float textHeight();

   /** Pushes a virtual-coordinate clip rectangle. Must be paired with popClip. */
   void pushClip(float x, float y, float width, float height);

   void popClip();

   /** Optional texture hook. The default implementation draws nothing. */
   default void texture(String key, float x, float y, float width, float height, int tint) {
   }

   /** Trims text to a pixel width using this renderer's font metrics. */
   default String trim(String text, float maxWidth) {
      String value = text == null ? "" : text;
      if (maxWidth <= 0.0F) { return ""; }
      if (textWidth(value) <= maxWidth) {
         return value;
      }

      String ellipsis = "...";
      if (textWidth(ellipsis) > maxWidth) { ellipsis = ""; }
      float budget = Math.max(0.0F, maxWidth - textWidth(ellipsis));
      int end = value.length();
      while (end > 0 && textWidth(value.substring(0, end)) > budget) {
         end--;
      }

      return value.substring(0, end) + ellipsis;
   }
}
