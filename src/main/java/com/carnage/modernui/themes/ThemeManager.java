package com.carnage.modernui.themes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Optional theme selection helper for adapters. It holds the ordered theme list,
 * the active theme and the default fallback; persistence remains the adapter's
 * responsibility through {@link com.carnage.modernui.core.GuiPreferences}.
 */
public final class ThemeManager {
   private final List<Theme> themes;
   private final Theme fallback;
   private Theme current;

   public ThemeManager(List<Theme> themes, String preferred, Theme fallback) {
      List<Theme> copy = themes == null ? new ArrayList<Theme>() : new ArrayList<Theme>(themes);
      if (copy.isEmpty()) {
         copy.addAll(ThemeCatalog.defaults());
      }
      this.themes = Collections.unmodifiableList(copy);
      this.fallback = fallback == null ? ThemeCatalog.defaultTheme() : fallback;
      this.current = ThemeCatalog.byName(this.themes, preferred, this.fallback);
   }

   public static ThemeManager defaults() {
      return new ThemeManager(ThemeCatalog.defaults(), ThemeCatalog.DEFAULT_THEME,
         ThemeCatalog.defaultTheme());
   }

   public List<Theme> themes() {
      return this.themes;
   }

   public Theme current() {
      return this.current;
   }

   public Theme fallback() {
      return this.fallback;
   }

   public Theme select(String name) {
      this.current = ThemeCatalog.byName(this.themes, name, this.fallback);
      return this.current;
   }

   public Theme select(Theme theme) {
      if (theme != null) {
         this.current = theme;
      }
      return this.current;
   }

   public Theme restoreDefault() {
      this.current = this.fallback;
      return this.current;
   }

   public String[] names() {
      return ThemeCatalog.names(this.themes);
   }
}
