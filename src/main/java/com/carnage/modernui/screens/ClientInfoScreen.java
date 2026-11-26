package com.carnage.modernui.screens;

import com.carnage.modernui.core.GuiHost;
import com.carnage.modernui.core.GuiRenderContext;
import com.carnage.modernui.core.GuiRenderer;
import com.carnage.modernui.core.PortableScreen;
import com.carnage.modernui.core.UiLayout;
import com.carnage.modernui.core.Widgets;
import com.carnage.modernui.themes.Theme;

/**
 * Portable replacement for the Modern GUI's Client button. It only displays
 * branding and GUI information; it intentionally replaces no target-client
 * gameplay settings.
 */
public final class ClientInfoScreen extends PortableScreen {
   private float panelX;
   private float panelY;
   private float panelW;
   private float panelH;

   public ClientInfoScreen(GuiHost host) {
      super(host);
   }

   private void layout() {
      float width = this.host.viewport().virtualWidth;
      float height = this.host.viewport().virtualHeight;
      this.panelW = Math.min(width - 24.0F, 360.0F);
      this.panelH = Math.min(height - 24.0F, 230.0F);
      this.panelX = (width - this.panelW) / 2.0F;
      this.panelY = (height - this.panelH) / 2.0F;
   }

   public void render(GuiRenderContext context, float mouseX, float mouseY) {
      this.layout();
      Theme theme = context.theme;
      GuiRenderer renderer = context.renderer;
      renderer.background(theme);
      renderer.beginFrame(context.viewport);
      renderer.roundedRect(this.panelX, this.panelY, this.panelW, this.panelH, 6.0F, theme.panel);
      renderer.roundedRect(this.panelX, this.panelY, this.panelW, 22.0F, 6.0F, theme.header);
      renderer.text(context.branding.title, this.panelX + 8.0F, this.panelY + 7.0F, theme.text);
      renderer.text("ESC back", this.panelX + this.panelW - 52.0F, this.panelY + 7.0F, theme.dim);

      Widgets.badge(renderer, this.panelX + 10.0F, this.panelY + 34.0F, 38.0F,
         context.branding.logoGlyph, theme.accent);
      renderer.text(context.branding.title, this.panelX + 56.0F, this.panelY + 36.0F, theme.text);
      if (!context.branding.version.isEmpty()) {
         renderer.text("Version " + context.branding.version, this.panelX + 56.0F,
            this.panelY + 47.0F, theme.dim);
      }
      if (!context.branding.subtitle.isEmpty()) {
         Widgets.trimmed(renderer, context.branding.subtitle, this.panelX + 56.0F,
            this.panelY + 58.0F, this.panelW - 66.0F, theme.dim);
      }

      int modules = this.host.adapter().modules().size();
      int categories = this.host.adapter().categories().size();
      renderer.roundedRect(this.panelX + 10.0F, this.panelY + 84.0F, this.panelW - 20.0F,
         1.0F, 0.5F, 0xFF26262F);
      renderer.text("Modules: " + modules, this.panelX + 12.0F, this.panelY + 94.0F, theme.text);
      renderer.text("Categories: " + categories, this.panelX + 12.0F, this.panelY + 106.0F, theme.text);
      renderer.text("Theme: " + theme.name, this.panelX + 12.0F, this.panelY + 118.0F, theme.text);
      Widgets.trimmed(renderer,
         "This panel is the portable presentation shell. Your own client supplies modules, settings, keybinds and persistence through ClientGuiAdapter.",
         this.panelX + 12.0F, this.panelY + 140.0F, this.panelW - 24.0F, theme.dim);

      float buttonY = this.panelY + this.panelH - 26.0F;
      boolean hover = UiLayout.contains(mouseX, mouseY, this.panelX + 8.0F, buttonY, 70.0F, 16.0F);
      renderer.roundedRect(this.panelX + 8.0F, buttonY, 70.0F, 16.0F, 3.0F,
         hover ? theme.rowHover : theme.row);
      renderer.text("Back", this.panelX + 15.0F, buttonY + 4.0F, theme.text);
      renderer.endFrame();
   }

   public boolean mouseClicked(float mouseX, float mouseY, int button) {
      if (button == 1) return this.host.copyTextAt(mouseX, mouseY);
      if (button != 0) return false;
      this.layout();
      float buttonY = this.panelY + this.panelH - 26.0F;
      if (UiLayout.contains(mouseX, mouseY, this.panelX + 8.0F, buttonY, 70.0F, 16.0F)) {
         this.host.back();
      }

      return true;
   }

   public boolean keyPressed(char typedChar, int keyCode) {
      if (keyCode == 1) {
         this.host.back();
         return true;
      }

      return false;
   }
}
