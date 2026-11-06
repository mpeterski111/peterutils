package com.carnage.modernui.core;

/**
 * Coordinate information for one frame.
 *
 * <p>{@code virtualWidth}/{@code virtualHeight} are the GUI design units used by
 * the screens. {@code designScale} scales those units to Minecraft's GUI pixels;
 * {@code pixelScale} converts them to framebuffer pixels for scissor rectangles.
 * The original Modern GUI derives these from {@code ScaledResolution} and the
 * {@code 2 / scaleFactor} adaptive scale.</p>
 */
public final class GuiViewport {
   public final float virtualWidth;
   public final float virtualHeight;
   public final float designScale;
   public final float pixelScale;
   public final int framebufferHeight;

   public GuiViewport(float virtualWidth, float virtualHeight, float designScale,
                      float pixelScale, int framebufferHeight) {
      this.virtualWidth = Math.max(1.0F, virtualWidth);
      this.virtualHeight = Math.max(1.0F, virtualHeight);
      this.designScale = designScale <= 0.0F ? 1.0F : designScale;
      this.pixelScale = pixelScale <= 0.0F ? this.designScale : pixelScale;
      this.framebufferHeight = Math.max(1, framebufferHeight);
   }

   /**
    * Builds the viewport from Minecraft-like scaled dimensions.
    *
    * @param scaledWidth GUI-scaled width (Minecraft {@code ScaledResolution.getScaledWidth})
    * @param scaledHeight GUI-scaled height
    * @param guiScaleFactor Minecraft GUI scale factor
    * @param displayWidth framebuffer width
    * @param displayHeight framebuffer height
    */
   public static GuiViewport fromScaled(int scaledWidth, int scaledHeight, int guiScaleFactor,
                                        int displayWidth, int displayHeight) {
      float design = guiScaleFactor <= 0 ? 1.0F : 2.0F / guiScaleFactor;
      float virtualWidth = Math.max(1.0F, scaledWidth / design);
      float virtualHeight = Math.max(1.0F, scaledHeight / design);
      float pixelScale = virtualWidth <= 0.0F ? design : displayWidth / virtualWidth;
      return new GuiViewport(virtualWidth, virtualHeight, design, pixelScale, displayHeight);
   }

   /** A plain 1:1 viewport, useful for tests and headless previews. */
   public static GuiViewport of(float width, float height) {
      return new GuiViewport(width, height, 1.0F, 1.0F, (int)Math.max(1.0F, height));
   }
}
