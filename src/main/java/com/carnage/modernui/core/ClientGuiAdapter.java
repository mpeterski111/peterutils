package com.carnage.modernui.core;

import com.carnage.modernui.input.KeyNames;
import com.carnage.modernui.themes.Theme;
import java.util.List;

/**
 * The complete integration surface for a target client.
 *
 * <p>The GUI never imports a gameplay module, a keybind implementation or a
 * configuration manager. It renders the adapter's modules and calls the
 * getters/setters carried by {@link GuiModule} and {@link GuiSetting}.</p>
 */
public interface ClientGuiAdapter {
   Branding branding();

   /** Ordered category names. The GUI appends its own "All" category. */
   List<String> categories();

   List<GuiModule> modules();

   GuiPreferences preferences();

   List<Theme> themes();

   Theme currentTheme();

   Theme defaultTheme();

   /** Applies and persists the selected theme through the client's config. */
   void applyTheme(Theme theme);

   void save();

   KeyNames keyNames();

   IconProvider iconProvider();

   default int moduleNameColor(GuiModule module, Theme theme) { return theme.text; }

   /** Optional status line/tooltip provider; implementations may ignore it. */
   default void notify(String message) {
   }
}
