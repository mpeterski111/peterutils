package com.carnage.modernui.core;

/** ARGB colour helpers. */
public final class ColorUtil {
   private ColorUtil() {
   }

   public static int mix(int from, int to, float progress) {
      float p = Math.max(0.0F, Math.min(1.0F, progress));
      int a = (int)((from >> 24 & 0xFF) + ((to >> 24 & 0xFF) - (from >> 24 & 0xFF)) * p);
      int r = (int)((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * p);
      int g = (int)((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * p);
      int b = (int)((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * p);
      return a << 24 | r << 16 | g << 8 | b;
   }

   public static int withAlpha(int argb, float alpha) {
      int a = (int)(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
      return (argb & 0x00FFFFFF) | a << 24;
   }

   public static String hex(int argb) {
      return String.format("#%08X", argb);
   }
}
