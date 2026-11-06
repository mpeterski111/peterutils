package com.carnage.modernui.themes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The five Modern GUI themes exported from Carnage.
 *
 * <p>Ember is the default. The order is the order shown by the exported theme
 * browser. Colors are deliberately copied from the source GUI so the shell keeps
 * the same visual identity; names and accents can be replaced by an adapter.</p>
 */
public final class ThemeCatalog {
   public static final String DEFAULT_THEME = "Ember";

   private static final Theme EMBER = new Theme(
      "Ember", 0xF0140C08, 0xFF1C110A, 0xFF22150D, 0xFF302013, 0xFF3A2414,
      0xFFFFEDE0, 0xFFB59580, 0xFFFF8A3D, 0xFFB35A1F, 0xF00F0704,
      0xFFFF8A3D, 0xFFFFA868, 0xFF1A0D06, "\u00a76");

   private static final Theme CARNAGE_DEFAULT = new Theme(
      "Carnage Default", 0xF0101014, 0xFF15151B, 0xFF1B1B22, 0xFF22222C, 0xFF202833,
      0xFFEDEDF2, 0xFF8B8B99, 0xFF4FA8E8, 0xFF2F6E9E, 0xF00A0A0E,
      0xFF4FA8E8, 0xFF6BBAF0, 0xFF0B0B0F, "\u00a7b");

   private static final Theme MIDNIGHT = new Theme(
      "Midnight", 0xF0080C18, 0xFF0D1424, 0xFF121A2C, 0xFF1A2540, 0xFF1B2C4A,
      0xFFE6ECFF, 0xFF8492B5, 0xFF5B8CFF, 0xFF2C4A99, 0xF0050710,
      0xFF5B8CFF, 0xFF7CA3FF, 0xFF070A14, "\u00a79");

   private static final Theme CRIMSON = new Theme(
      "Crimson", 0xF0140809, 0xFF1D0D0F, 0xFF241114, 0xFF32171B, 0xFF3D1B20,
      0xFFF7E6E8, 0xFFB58C92, 0xFFE8535F, 0xFF9B2E38, 0xF00F0506,
      0xFFE8535F, 0xFFF0707B, 0xFF1A080A, "\u00a7c");

   private static final Theme OCEAN = new Theme(
      "Ocean", 0xF0061416, 0xFF0B1D20, 0xFF102428, 0xFF173238, 0xFF1B3D43,
      0xFFE2F7F5, 0xFF86AAA8, 0xFF35D0C0, 0xFF1D8F86, 0xF0040F11,
      0xFF35D0C0, 0xFF55E4D5, 0xFF041012, "\u00a73");

   private static final List<Theme> DEFAULTS;

   static {
      List<Theme> themes = new ArrayList<Theme>();
      themes.add(EMBER);
      themes.add(CARNAGE_DEFAULT);
      themes.add(MIDNIGHT);
      themes.add(CRIMSON);
      themes.add(OCEAN);
      DEFAULTS = Collections.unmodifiableList(themes);
   }

   private ThemeCatalog() {
   }

   public static List<Theme> defaults() {
      return DEFAULTS;
   }

   public static Theme defaultTheme() {
      return EMBER;
   }

   public static String[] names(List<Theme> themes) {
      String[] names = new String[themes.size()];
      for (int index = 0; index < themes.size(); index++) {
         names[index] = themes.get(index).name;
      }

      return names;
   }

   public static Theme byName(List<Theme> themes, String name, Theme fallback) {
      if (themes != null) {
         for (Theme theme : themes) {
            if (theme.name.equalsIgnoreCase(name == null ? "" : name.trim())) {
               return theme;
            }
         }
      }

      return fallback == null ? EMBER : fallback;
   }
}
