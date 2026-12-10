package com.carnage.modernui.core;

import com.carnage.modernui.input.KeyNames;
import com.carnage.modernui.input.Keybinds;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * A portable setting descriptor. The target client owns the value and applies
 * every change; the GUI only renders the control and calls the setter.
 *
 * <p>Supported controls: toggle, number slider, mode dropdown, keybind, text,
 * colour and action button. Advanced settings are collapsed by the settings
 * screen; visibility can be conditional.</p>
 */
public abstract class GuiSetting {
   public final String id;
   public final String label;
   private String description = "";
   private boolean advanced;
   private BooleanSupplier visibility;

   protected GuiSetting(String id, String label) {
      this.id = id == null ? "" : id;
      this.label = label == null ? "" : label;
   }

   public GuiSetting advanced() {
      this.advanced = true;
      return this;
   }

   public GuiSetting visibleWhen(BooleanSupplier condition) {
      this.visibility = condition;
      return this;
   }

   public GuiSetting description(String text) {
      this.description = text == null ? "" : text;
      return this;
   }

   public String description() {
      return this.description;
   }

   public boolean isVisible() {
      return this.visibility == null || this.visibility.getAsBoolean();
   }

   public boolean isAdvanced() {
      return this.advanced;
   }

   public static final class Toggle extends GuiSetting {
      private final BooleanSupplier getter;
      private final Consumer<Boolean> setter;

      public Toggle(String id, String label, BooleanSupplier getter, Consumer<Boolean> setter) {
         super(id, label);
         this.getter = getter;
         this.setter = setter;
      }

      public boolean get() { return this.getter.getAsBoolean(); }
      public void set(boolean value) { this.setter.accept(value); }
      public void toggle() { this.set(!this.get()); }
   }

   public static final class Number extends GuiSetting {
      public final double min;
      public final double max;
      public final boolean integer;
      public final String suffix;
      private final DoubleSupplier getter;
      private final DoubleConsumer setter;

      public Number(String id, String label, double min, double max, boolean integer,
                    String suffix, DoubleSupplier getter, DoubleConsumer setter) {
         super(id, label);
         this.min = min;
         this.max = max;
         this.integer = integer;
         this.suffix = suffix == null ? "" : suffix;
         this.getter = getter;
         this.setter = setter;
      }

      public double get() { return this.getter.getAsDouble(); }

      public void set(double value) {
         if (!Double.isFinite(value)) { return; }
         double clamped = Math.max(this.min, Math.min(this.max, value));
         clamped = this.integer ? Math.round(clamped) : Math.round(clamped * 100.0D) / 100.0D;
         this.setter.accept(clamped);
      }

      public float progress() {
         if (this.max - this.min == 0.0D) { return 0.0F; }
         double value = (get() - this.min) / (this.max - this.min);
         return Double.isFinite(value) ? (float)Math.max(0.0D, Math.min(1.0D, value)) : 0.0F;
      }

      public void setProgress(float progress) {
         if (!Float.isFinite(progress)) { return; }
         float p = Math.max(0.0F, Math.min(1.0F, progress));
         set(this.min + (this.max - this.min) * p);
      }

      public String display() {
         return display(get());
      }

      public String display(double value) {
         return this.integer ? (long)value + this.suffix
            : Math.round(value * 100.0D) / 100.0D + this.suffix;
      }
   }

   /** A presentation-only pair; both original setters and visibility rules remain in charge. */
   public static final class Range extends GuiSetting {
      public final Number lower;
      public final Number upper;

      public Range(String label, Number lower, Number upper) {
         super(lower.id + ":" + upper.id, label);
         this.lower = lower;
         this.upper = upper;
         if (lower.isAdvanced()) advanced();
         description(lower.description());
      }

      public String display(Number number) {
         String value = number.display();
         return label.equalsIgnoreCase(number.suffix.strip()) && !number.suffix.isEmpty()
            ? value.substring(0, value.length() - number.suffix.length()) : value;
      }
   }

   public static final class Mode extends GuiSetting {
      private final List<String> options;
      private final Supplier<List<String>> dynamicOptions;
      private final Supplier<String> getter;
      private final Consumer<String> setter;

      public Mode(String id, String label, List<String> options, Supplier<String> getter,
                  Consumer<String> setter) {
         super(id, label);
         this.options = Collections.unmodifiableList(new ArrayList<String>(options));
         this.dynamicOptions = null;
         this.getter = getter;
         this.setter = setter;
      }

      public Mode(String id, String label, Supplier<List<String>> options, Supplier<String> getter,
                  Consumer<String> setter) {
         super(id, label);
         this.options = List.of();
         this.dynamicOptions = options;
         this.getter = getter;
         this.setter = setter;
      }

      public List<String> options() {
         return this.dynamicOptions == null ? this.options : List.copyOf(this.dynamicOptions.get());
      }

      public String get() {
         String value = this.getter.get();
         return value == null ? this.options().get(0) : value;
      }

      public void set(String value) {
         if (this.options().contains(value)) { this.setter.accept(value); }
      }

      public void cycle(int direction) {
         List<String> current = this.options();
         if (current.isEmpty()) return;
         int index = Math.max(0, current.indexOf(get()));
         int next = Math.floorMod(index + direction, current.size());
         this.setter.accept(current.get(next));
      }

      public int index() { return Math.max(0, this.options().indexOf(get())); }
   }

   public static final class Keybind extends GuiSetting {
      private final IntSupplier getter;
      private final IntConsumer setter;

      public Keybind(String id, String label, IntSupplier getter, IntConsumer setter) {
         super(id, label);
         this.getter = getter;
         this.setter = setter;
      }

      public int get() { return this.getter.getAsInt(); }
      public void set(int code) { this.setter.accept(code); }
      public String display(KeyNames names) { return Keybinds.display(get(), names); }
   }

   public static final class Text extends GuiSetting {
      public final boolean numericOnly;
      public final int maxLength;
      private final Supplier<String> getter;
      private final Consumer<String> setter;

      public Text(String id, String label, boolean numericOnly, int maxLength,
                  Supplier<String> getter, Consumer<String> setter) {
         super(id, label);
         this.numericOnly = numericOnly;
         this.maxLength = maxLength;
         this.getter = getter;
         this.setter = setter;
      }

      public String get() {
         String value = this.getter.get();
         return value == null ? "" : value;
      }

      public void set(String value) {
         String clean = value == null ? "" : value.trim();
         if (this.maxLength > 0 && clean.length() > this.maxLength) {
            clean = clean.substring(0, this.maxLength);
         }
         this.setter.accept(clean);
      }

      public boolean accepts(char c) {
         return c >= ' ' && (!this.numericOnly || Character.isDigit(c));
      }
   }

   public static final class Color extends GuiSetting {
      private static final int[] DEFAULT_PALETTE = {
         0xFFFFFFFF, 0xFFE8535F, 0xFFFF8A3D, 0xFFFFD166, 0xFF35D0C0,
         0xFF4FA8E8, 0xFF5B8CFF, 0xFF9B6CFF, 0xFFB59580, 0xFF8B8B99,
         0xFF202028, 0xFF000000
      };
      private final IntSupplier getter;
      private final IntConsumer setter;
      private final int[] palette;
      private Runnable picker;

      public Color(String id, String label, IntSupplier getter, IntConsumer setter) {
         this(id, label, getter, setter, DEFAULT_PALETTE);
      }

      public Color(String id, String label, IntSupplier getter, IntConsumer setter, int[] palette) {
         super(id, label);
         this.getter = getter;
         this.setter = setter;
         this.palette = palette == null || palette.length == 0
            ? Arrays.copyOf(DEFAULT_PALETTE, DEFAULT_PALETTE.length) : Arrays.copyOf(palette, palette.length);
      }

      public int get() { return this.getter.getAsInt(); }
      public void set(int argb) { this.setter.accept(argb); }

      public Color withPicker(Runnable picker) {
         this.picker = picker;
         return this;
      }

      public void activate() {
         if (this.picker != null) this.picker.run();
         else cycle();
      }

      public void cycle() {
         int current = get();
         for (int index = 0; index < this.palette.length; index++) {
            if (this.palette[index] == current) {
               set(this.palette[(index + 1) % this.palette.length]);
               return;
            }
         }
         set(this.palette[0]);
      }

      public String hex() {
         return String.format("#%06X", get() & 0x00FFFFFF);
      }
   }

   public static final class Action extends GuiSetting {
      private final Runnable action;

      public Action(String id, String label, Runnable action) {
         super(id, label);
         this.action = action;
      }

      public void run() { this.action.run(); }
   }
}
