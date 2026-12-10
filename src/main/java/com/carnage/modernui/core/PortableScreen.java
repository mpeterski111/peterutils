package com.carnage.modernui.core;

/** Base class for the exported screens. Coordinates are virtual GUI units. */
public abstract class PortableScreen {
   protected final GuiHost host;

   protected PortableScreen(GuiHost host) {
      this.host = host;
   }

   public void init() {
   }

   public abstract void render(GuiRenderContext context, float mouseX, float mouseY);

   public boolean mouseClicked(float mouseX, float mouseY, int button) {
      return false;
   }

   public boolean mouseClicked(float mouseX, float mouseY, int button, boolean doubleClick) {
      return mouseClicked(mouseX, mouseY, button);
   }

   public void mouseDragged(float mouseX, float mouseY, int button) {
   }

   public void mouseReleased(float mouseX, float mouseY, int button) {
   }

   public boolean keyPressed(char typedChar, int keyCode) {
      return false;
   }

   /** Separates navigation keys from the host's bindable key codes. */
   public boolean keyPressed(char typedChar, int navigationKey, int bindingKey) {
      return keyPressed(typedChar, navigationKey);
   }

   public void mouseScrolled(float delta) {
   }

   public boolean textCommand(TextCommand command, String clipboard) {
      return false;
   }

   public void onClosed() {
   }
}
