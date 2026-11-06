package com.carnage.modernui.themes;

/**
 * Immutable palette for the Modern GUI.
 *
 * <p>The field names and ARGB values are the same ones used by the Carnage Modern
 * GUI, so an integration can reproduce the original appearance without reading
 * Carnage's configuration classes. A target client may add its own themes by
 * constructing more instances and returning them from its adapter.</p>
 */
public final class Theme {
   public final String name;
   public final int panel;
   public final int header;
   public final int row;
   public final int rowHover;
   public final int rowActive;
   public final int text;
   public final int dim;
   public final int accent;
   public final int accentSoft;
   public final int background;
   public final int enabled;
   public final int enabledHover;
   public final int darkText;
   /** Chat prefix retained for clients that still show a theme confirmation. */
   public final String chatCode;

   public Theme(String name, int panel, int header, int row, int rowHover, int rowActive,
                int text, int dim, int accent, int accentSoft, int background,
                int enabled, int enabledHover, int darkText, String chatCode) {
      this.name = name == null ? "Theme" : name;
      this.panel = panel;
      this.header = header;
      this.row = row;
      this.rowHover = rowHover;
      this.rowActive = rowActive;
      this.text = text;
      this.dim = dim;
      this.accent = accent;
      this.accentSoft = accentSoft;
      this.background = background;
      this.enabled = enabled;
      this.enabledHover = enabledHover;
      this.darkText = darkText;
      this.chatCode = chatCode == null ? "" : chatCode;
   }

   public Theme withName(String newName) {
      return new Theme(newName, this.panel, this.header, this.row, this.rowHover, this.rowActive,
         this.text, this.dim, this.accent, this.accentSoft, this.background,
         this.enabled, this.enabledHover, this.darkText, this.chatCode);
   }

   /** Rebrands a theme without losing its spacing or contrast treatment. */
   public Theme withAccent(int newAccent, int newAccentSoft) {
      return new Theme(this.name, this.panel, this.header, this.row, this.rowHover, this.rowActive,
         this.text, this.dim, newAccent, newAccentSoft, this.background,
         newAccent, newAccentSoft, this.darkText, this.chatCode);
   }
}
