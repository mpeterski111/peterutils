package com.carnage.modernui.core;

import com.carnage.modernui.input.KeyNames;
import com.carnage.modernui.themes.Theme;

/**
 * The screen host. A Minecraft bridge implements this over its {@code GuiScreen}
 * stack and renderer.
 */
public interface GuiHost {
   GuiRenderer renderer();

   GuiViewport viewport();

   ClientGuiAdapter adapter();

   Theme theme();

   default int settingsAccent() { return 0xFFE86098; }

   KeyNames keyNames();

   float deltaSeconds();

   long nowMillis();

   void openSettings(GuiModule module);

   void openThemes();

   void openClientInfo();

   void back();

   void close();

   void save();

   void applyTheme(Theme theme);

   void status(String message);

   default void copyText(String text) { }

   default boolean copyTextAt(float x, float y) { return false; }
}
