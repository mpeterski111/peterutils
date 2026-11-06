package com.carnage.modernui.core;

import java.util.LinkedHashMap;
import java.util.Map;

/** In-memory preference bridge for demos and tests. */
public final class MemoryPreferences implements GuiPreferences {
   private final Map<String, String> values = new LinkedHashMap<String, String>();
   public int saveCount;

   public String get(String key, String fallback) {
      String value = this.values.get(key);
      return value == null ? fallback : value;
   }

   public void put(String key, String value) {
      if (key != null) {
         this.values.put(key, value == null ? "" : value);
      }
   }

   public void save() {
      this.saveCount++;
   }

   public Map<String, String> values() {
      return this.values;
   }
}
