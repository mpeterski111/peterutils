package com.carnage.modernui.core;

import com.carnage.modernui.input.KeyNames;
import com.carnage.modernui.themes.Theme;

/** Per-frame data handed to a portable screen. */
public final class GuiRenderContext {
   public final GuiRenderer renderer;
   public final GuiViewport viewport;
   public final Theme theme;
   public final Branding branding;
   public final KeyNames keyNames;
   public final float deltaSeconds;

   public GuiRenderContext(GuiRenderer renderer, GuiViewport viewport, Theme theme,
                           Branding branding, KeyNames keyNames, float deltaSeconds) {
      this.renderer = renderer;
      this.viewport = viewport;
      this.theme = theme;
      this.branding = branding;
      this.keyNames = keyNames;
      this.deltaSeconds = Math.max(0.0F, Math.min(0.25F, deltaSeconds));
   }
}
