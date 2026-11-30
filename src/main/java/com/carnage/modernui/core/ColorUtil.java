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

   /** Chooses readable header text from relative sRGB luminance. */
   public static int headerInk(int background, int darkInk) {
      double luminance = 0.2126 * linear(background >> 16 & 255)
         + 0.7152 * linear(background >> 8 & 255) + 0.0722 * linear(background & 255);
      return luminance > 0.179 ? darkInk : 0xFFF4F4F4;
   }

   private static double linear(int channel) {
      double value = channel / 255.0;
      return value <= 0.04045 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
   }
}
