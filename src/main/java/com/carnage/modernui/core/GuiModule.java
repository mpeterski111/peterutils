package com.carnage.modernui.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A module supplied by the target client. The GUI reads the display fields and
 * calls the callbacks; it never knows what the module does.
 */
public final class GuiModule {
   public final String id;
   public final String name;
   public final String description;
   public final String category;
   public final boolean experimental;
   public final List<GuiSetting> settings = new ArrayList<GuiSetting>();
   private final String iconGlyph;
   private final int accentColor;
   private final BooleanSupplier enabledGetter;
   private final Consumer<Boolean> enabledSetter;
   private final Supplier<String> statusSupplier;
   public float hover;

   public GuiModule(String id, String name, String description, String category,
                    boolean experimental, BooleanSupplier enabledGetter, Consumer<Boolean> enabledSetter) {
      this(id, name, description, category, null, 0, experimental, enabledGetter, enabledSetter, null);
   }

   public GuiModule(String id, String name, String description, String category,
                    String iconGlyph, int accentColor, boolean experimental,
                    BooleanSupplier enabledGetter, Consumer<Boolean> enabledSetter,
                    Supplier<String> statusSupplier) {
      this.id = id == null ? "" : id;
      this.name = name == null ? "" : name;
      this.description = description == null ? "" : description;
      this.category = category == null ? "Other" : category;
      this.iconGlyph = iconGlyph == null ? "" : iconGlyph;
      this.accentColor = accentColor;
      this.experimental = experimental;
      this.enabledGetter = enabledGetter;
      this.enabledSetter = enabledSetter;
      this.statusSupplier = statusSupplier;
   }

   public GuiModule add(GuiSetting setting) {
      if (setting != null) { this.settings.add(setting); }
      return this;
   }

   public boolean isEnabled() { return this.enabledGetter.getAsBoolean(); }
   public boolean canToggle() { return this.enabledSetter != null; }
   public void setEnabled(boolean enabled) {
      if (canToggle()) { this.enabledSetter.accept(enabled); }
   }
   public void toggle() { setEnabled(!isEnabled()); }

   public boolean hasSettings() { return !this.settings.isEmpty(); }

   public String status() {
      try {
         String value = this.statusSupplier == null ? "" : this.statusSupplier.get();
         return value == null ? "" : value;
      } catch (Throwable ignored) {
         return "";
      }
   }

   public String glyph() {
      if (!this.iconGlyph.isEmpty()) { return this.iconGlyph; }
      String clean = this.name.trim();
      if (clean.isEmpty()) { return "?"; }

      StringBuilder builder = new StringBuilder();
      builder.append(Character.toUpperCase(clean.charAt(0)));
      for (int index = 1; index < clean.length() && builder.length() < 2; index++) {
         char c = clean.charAt(index);
         if (Character.isUpperCase(c)) { builder.append(c); }
      }

      return builder.toString();
   }

   public int accent() {
      return this.accentColor != 0 ? this.accentColor : CategoryColors.accent(this.category);
   }
}
