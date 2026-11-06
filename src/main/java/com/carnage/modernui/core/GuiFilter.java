package com.carnage.modernui.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Pure search and category helpers for the Modern GUI. */
public final class GuiFilter {
   public static final String CATEGORY_ALL = "All";

   private GuiFilter() {
   }

   /** Appends the synthetic All category after the adapter's ordered categories. */
   public static List<String> categoriesWithAll(List<String> categories) {
      List<String> result = new ArrayList<String>();
      if (categories != null) {
         for (String category : categories) {
            if (category != null && !category.trim().isEmpty()
               && !CATEGORY_ALL.equalsIgnoreCase(category.trim())
               && !containsIgnoreCase(result, category.trim())) {
               result.add(category.trim());
            }
         }
      }

      result.add(CATEGORY_ALL);
      return result;
   }

   public static String sanitizeCategory(String wanted, List<String> categories) {
      if (wanted != null) {
         for (String category : categoriesWithAll(categories)) {
            if (category.equalsIgnoreCase(wanted.trim())) {
               return category;
            }
         }
      }

      return CATEGORY_ALL;
   }

   public static boolean matchesModule(GuiModule module, String query) {
      if (module == null) {
         return false;
      }

      if (matches(query, module.name, module.description, module.category, module.status())) {
         return true;
      }

      for (GuiSetting setting : module.settings) {
         if (matches(query, setting.label, setting.description())) {
            return true;
         }
      }

      return false;
   }

   /** Case-insensitive substring search; an empty query matches everything. */
   public static boolean matches(String query, String... fields) {
      String needle = normalize(query);
      if (needle.isEmpty()) {
         return true;
      }

      if (fields != null) {
         for (String field : fields) {
            if (normalize(field).contains(needle)) {
               return true;
            }
         }
      }

      return false;
   }

   public static float clampScroll(float value, float maxScroll) {
      return Math.max(0.0F, Math.min(Math.max(0.0F, maxScroll), value));
   }

   public static String normalize(String value) {
      return value == null ? "" : value.toLowerCase(Locale.ROOT).trim();
   }

   private static boolean containsIgnoreCase(List<String> values, String wanted) {
      for (String value : values) {
         if (value.equalsIgnoreCase(wanted)) {
            return true;
         }
      }

      return false;
   }
}
