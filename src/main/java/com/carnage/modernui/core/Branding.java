package com.carnage.modernui.core;

/**
 * Configurable branding for the exported shell. A target client should replace
 * these values with its own name, version and optional logo.
 */
public final class Branding {
   public final String title;
   public final String shortTitle;
   public final String version;
   public final String subtitle;
   /** Text shown in the procedural square logo when no texture is supplied. */
   public final String logoGlyph;
   /** Optional renderer-specific texture key. The default renderer ignores it. */
   public final String logoTextureKey;

   public Branding(String title, String shortTitle, String version, String subtitle,
                   String logoGlyph, String logoTextureKey) {
      this.title = title == null || title.trim().isEmpty() ? "Client" : title.trim();
      this.shortTitle = shortTitle == null || shortTitle.trim().isEmpty()
         ? initialism(this.title) : shortTitle.trim();
      this.version = version == null ? "" : version.trim();
      this.subtitle = subtitle == null ? "" : subtitle.trim();
      this.logoGlyph = logoGlyph == null || logoGlyph.trim().isEmpty()
         ? initialism(this.title) : logoGlyph.trim();
      this.logoTextureKey = logoTextureKey;
   }

   public static Branding of(String title, String version) {
      return new Branding(title, null, version, "", null, null);
   }

   private static String initialism(String value) {
      String clean = value == null ? "" : value.trim();
      if (clean.isEmpty()) {
         return "UI";
      }

      StringBuilder builder = new StringBuilder();
      for (int index = 0; index < clean.length() && builder.length() < 2; index++) {
         char c = clean.charAt(index);
         if (builder.length() == 0 && Character.isLetterOrDigit(c)) {
            builder.append(Character.toUpperCase(c));
         } else if (builder.length() > 0 && Character.isUpperCase(c)) {
            builder.append(c);
         }
      }

      if (builder.length() == 1 && clean.length() > 1) {
         char c = clean.charAt(1);
         if (Character.isLetterOrDigit(c)) {
            builder.append(Character.toUpperCase(c));
         }
      }

      return builder.length() == 0 ? "UI" : builder.toString();
   }
}
