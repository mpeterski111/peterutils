package com.carnage.modernui.core;

/** Pure geometry shared by the exported screens. */
public final class UiLayout {
   private UiLayout() {
   }

   /** Panel size that always fits the virtual screen and keeps a readable minimum. */
   public static float[] panel(float virtualWidth, float virtualHeight) {
      float width = Math.min(Math.max(1.0F, virtualWidth - 8.0F),
         Math.max(280.0F, virtualWidth * 0.82F));
      float height = Math.min(Math.max(1.0F, virtualHeight - 8.0F),
         Math.max(200.0F, virtualHeight * 0.86F));
      return new float[]{width, height};
   }

   /** Scissor rectangle in framebuffer pixels; pixelScale is framebuffer units per GUI unit. */
   public static int[] scissor(float x, float top, float width, float height, float pixelScale,
                               int displayHeight) {
      int[] out = new int[4];
      out[0] = (int)Math.floor(x * pixelScale);
      out[1] = (int)Math.floor(displayHeight - (top + height) * pixelScale);
      out[2] = Math.max(1, (int)Math.ceil(width * pixelScale));
      out[3] = Math.max(1, (int)Math.ceil(height * pixelScale));
      return out;
   }

   /** Scroll range for a row list; the last row is fully reachable at max scroll. */
   public static float maxScroll(int rows, float rowHeight, float gap, float viewport) {
      float content = rows <= 0 ? 0.0F : rows * (rowHeight + gap) - gap;
      return Math.max(0.0F, content - Math.max(1.0F, viewport));
   }

   /** True when a row intersects the visible viewport. */
   public static boolean rowVisible(float rowTop, float rowHeight, float viewTop, float viewBottom) {
      return rowTop + rowHeight > viewTop && rowTop < viewBottom;
   }

   public static boolean contains(float mouseX, float mouseY, float x, float y,
                                  float width, float height) {
      return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
   }

   public static float clamp(float value, float min, float max) {
      return Math.max(min, Math.min(max, value));
   }
}
