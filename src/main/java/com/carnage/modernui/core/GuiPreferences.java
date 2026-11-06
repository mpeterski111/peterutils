package com.carnage.modernui.core;

/** Small string preference bridge implemented by the target client's config. */
public interface GuiPreferences {
   String get(String key, String fallback);

   void put(String key, String value);

   void save();
}
