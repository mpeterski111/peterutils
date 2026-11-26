package com.carnage.modernui.screens;

import com.carnage.modernui.core.GuiHost;
import com.carnage.modernui.core.GuiModule;
import com.carnage.modernui.core.GuiRenderContext;
import com.carnage.modernui.core.GuiRenderer;
import com.carnage.modernui.core.GuiSetting;
import com.carnage.modernui.core.HoverFade;
import com.carnage.modernui.core.PortableScreen;
import com.carnage.modernui.core.UiLayout;
import com.carnage.modernui.core.Widgets;
import com.carnage.modernui.input.Keybinds;
import com.carnage.modernui.themes.Theme;
import java.util.ArrayList;
import java.util.List;

/**
 * Portable module settings screen.
 *
 * <p>Matches the Modern settings layout: branded header, module icon and
 * description, header toggle, scrollable rows, collapsible Advanced section and
 * the same control geometry. Mode settings now open a styled dropdown; colour
 * settings cycle a palette swatch.</p>
 */
public final class SettingsScreen extends PortableScreen {
   private static final float ROW_HEIGHT = 26.0F;
   private static final float ROW_GAP = 4.0F;
   private static final float HEADER_HEIGHT = 20.0F;
   private static final float CONTROL_GAP = 8.0F;
   private static final float SLIDER_WIDTH = 60.0F;
   private static final float TOGGLE_HEIGHT = 9.0F;
   private static final float MODULE_HEADER_HEIGHT = 40.0F;
   private static final float MODE_ROW_HEIGHT = 14.0F;

   private final GuiModule module;
   private final List<GuiSetting> settings = new ArrayList<GuiSetting>();
   private final List<GuiSetting> rows = new ArrayList<GuiSetting>();
   private final List<GuiSetting> boxRows = new ArrayList<GuiSetting>();
   private final List<float[]> rowBoxes = new ArrayList<float[]>();
   private final HoverFade hovers = new HoverFade();
   private final java.util.Map<GuiSetting, Float> controlLefts = new java.util.IdentityHashMap<>();

   private boolean advancedOpen;
   private float scroll;
   private float maxScroll;
   private float panelX;
   private float panelY;
   private float panelW;
   private float panelH;
   private float bodyTop;
   private float bodyBottom;
   private GuiSetting.Number dragging;
   private GuiSetting.Keybind capturing;
   private GuiSetting.Text editing;
   private GuiSetting.Number editingNumber;
   private boolean replaceNumberOnType;
   private String textBuffer = "";
   private GuiSetting.Mode openMode;
   private float[] modeBox;
   private final List<float[]> modeOptionBoxes = new ArrayList<float[]>();
   private final List<String> modeOptions = new ArrayList<String>();
   private int modeOffset;
   private GuiSetting hovered;
   private long hoveredSince;

   public SettingsScreen(GuiHost host, GuiModule module) {
      super(host);
      this.module = module;
      if (module != null) { this.settings.addAll(module.settings); }
   }

   public void init() {
      this.rebuildRows();
      this.scroll = 0.0F;
      this.hovers.clear();
      this.layout();
   }

   private void rebuildRows() {
      this.rows.clear();
      for (GuiSetting setting : this.settings) {
         if (!setting.isVisible()) { continue; }
         if (!setting.isAdvanced() || this.advancedOpen) { this.rows.add(setting); }
      }
      this.rows.sort((left, right) -> Boolean.compare(left.isAdvanced(), right.isAdvanced()));
   }

   private void layout() {
      float vw = this.host.viewport().virtualWidth;
      float vh = this.host.viewport().virtualHeight;
      this.panelW = Math.min(vw - 16.0F, Math.max(300.0F, Math.min(420.0F, vw * 0.6F)));
      this.panelH = Math.min(vh - 16.0F, Math.max(240.0F, vh * 0.82F));
      this.panelX = (vw - this.panelW) / 2.0F;
      this.panelY = (vh - this.panelH) / 2.0F;
      this.bodyTop = this.moduleHeaderTop() + MODULE_HEADER_HEIGHT + 10.0F;
      this.bodyBottom = this.panelY + this.panelH - 14.0F;
      float content = this.rows.size() * (ROW_HEIGHT + ROW_GAP)
         + (this.hasAdvanced() ? 18.0F : 0.0F);
      float viewport = Math.max(40.0F, this.bodyBottom - this.bodyTop);
      this.maxScroll = Math.max(0.0F, content - viewport);
      this.scroll = Math.max(0.0F, Math.min(this.maxScroll, this.scroll));
      this.layoutRows();
   }

   private boolean hasAdvanced() {
      for (GuiSetting setting : this.settings) {
         if (setting.isVisible() && setting.isAdvanced()) { return true; }
      }

      return false;
   }

   private int advancedCount() {
      int count = 0;
      for (GuiSetting setting : this.settings) {
         if (setting.isVisible() && setting.isAdvanced()) { count++; }
      }

      return count;
   }

   private float advancedHeaderTop() {
      int regularRows = this.rows.size() - (this.advancedOpen ? this.advancedCount() : 0);
      return this.bodyTop - this.scroll + regularRows * (ROW_HEIGHT + ROW_GAP);
   }

   private void layoutRows() {
      this.rowBoxes.clear();
      this.boxRows.clear();
      float y = this.bodyTop - this.scroll;
      float advancedTop = this.advancedHeaderTop() + 18.0F;
      for (GuiSetting setting : this.rows) {
         if (setting.isAdvanced()) y = Math.max(y, advancedTop);
         if (y + ROW_HEIGHT >= this.bodyTop - 2.0F && y <= this.bodyBottom + 2.0F) {
            this.rowBoxes.add(new float[]{this.panelX + 8.0F, y, this.panelW - 16.0F, ROW_HEIGHT});
            this.boxRows.add(setting);
         }

         y += ROW_HEIGHT + ROW_GAP;
      }
   }

   public void render(GuiRenderContext context, float mouseX, float mouseY) {
      this.layout();
      Theme theme = context.theme;
      GuiRenderer renderer = context.renderer;
      renderer.background(theme);
      renderer.beginFrame(context.viewport);

      renderer.roundedRect(this.panelX, this.panelY, this.panelW, this.panelH, 6.0F, theme.panel);
      renderer.roundedRect(this.panelX, this.panelY, this.panelW, HEADER_HEIGHT, 6.0F, theme.header);
      boolean backHover = UiLayout.contains(mouseX, mouseY, this.panelX + 6.0F,
         this.panelY + 4.0F, 16.0F, 12.0F);
      renderer.roundedRect(this.panelX + 6.0F, this.panelY + 4.0F, 16.0F, 12.0F, 3.0F,
         backHover ? 0xFF2A2A36 : 0xFF232330);
      float headerTextY = centerY(this.panelY, HEADER_HEIGHT, renderer.textHeight());
      renderer.text("<", this.panelX + 11.0F, headerTextY, theme.text);

      String brand = context.branding.title;
      float brandLeft = drawRight(renderer, brand, this.panelX + this.panelW - 8.0F,
         headerTextY, this.panelW * 0.42F, theme.dim);
      Widgets.trimmed(renderer, this.module == null ? "Settings" : this.module.name,
         this.panelX + 28.0F, headerTextY, brandLeft - this.panelX - 34.0F, theme.text);

      if (this.module != null) {
         float lineHeight = renderer.textHeight();
         float lineGap = 4.0F;
         float titleY = centerY(this.moduleHeaderTop(), MODULE_HEADER_HEIGHT, lineHeight * 2.0F + lineGap);
         float nameWidth = this.panelW - (this.module.canToggle() ? 82.0F : 54.0F);
         Widgets.icon(renderer, this.host.adapter().iconProvider(), this.module, this.panelX + 12.0F,
            centerY(this.moduleHeaderTop(), MODULE_HEADER_HEIGHT, 22.0F), 22.0F, this.module.accent());
         Widgets.trimmed(renderer, this.module.name, this.panelX + 42.0F, titleY, nameWidth, theme.text);
         Widgets.trimmed(renderer, this.module.description, this.panelX + 42.0F,
            titleY + lineHeight + lineGap, nameWidth, theme.dim);
         if (this.module.canToggle()) Widgets.toggle(renderer, this.panelX + this.panelW - 32.0F,
            this.moduleToggleY(), 18.0F, TOGGLE_HEIGHT, this.module.isEnabled(),
            theme.accent, 0xFF3A3A46);
      }

      renderer.roundedRect(this.panelX + 8.0F, this.bodyTop - 4.0F, this.panelW - 16.0F,
         1.0F, 0.5F, 0xFF26262F);
      this.drawRows(renderer, context, mouseX, mouseY);
      this.drawAdvanced(renderer, context, mouseX, mouseY);
      this.drawModePopup(renderer, context, mouseX, mouseY);

      if (this.hovered != null && !this.hovered.description().isEmpty()
         && this.openMode == null && this.capturing == null) {
         if (this.host.nowMillis() - this.hoveredSince > 350L) {
            Widgets.tooltip(renderer, this.hovered.description(), mouseX, mouseY,
               context.viewport.virtualWidth, context.viewport.virtualHeight, theme);
         }
      } else {
         this.hovered = null;
      }

      renderer.endFrame();
   }

   private void drawRows(GuiRenderer renderer, GuiRenderContext context,
                         float mouseX, float mouseY) {
      this.controlLefts.clear();
      renderer.pushClip(this.panelX, this.bodyTop, this.panelW, this.bodyBottom - this.bodyTop);
      GuiSetting hoveredNow = null;
      for (int index = 0; index < this.rowBoxes.size(); index++) {
         GuiSetting setting = this.boxRows.get(index);
         float[] box = this.rowBoxes.get(index);
         float y = box[1];
         boolean hover = mouseY >= this.bodyTop && mouseY <= this.bodyBottom
            && UiLayout.contains(mouseX, mouseY, box[0], y, box[2], box[3]);
         if (hover) { hoveredNow = setting; }
         float fade = this.hovers.update("setting:" + setting.id, hover, context.deltaSeconds);
         int fill = com.carnage.modernui.core.ColorUtil.mix(context.theme.row,
            context.theme.rowHover, fade);
         renderer.roundedRect(box[0], y, box[2], box[3], 4.0F, fill);
         float textY = centerY(y, ROW_HEIGHT, renderer.textHeight());
         float controlLeft = this.drawControl(renderer, context, setting, y, textY);
         this.controlLefts.put(setting, controlLeft);
         float labelX = box[0] + 8.0F;
         float labelWidth = controlLeft - CONTROL_GAP - labelX;
         if (labelWidth > 0.0F) {
            Widgets.trimmed(renderer, setting.label, labelX, textY, labelWidth, context.theme.text);
         }
      }

      if (hoveredNow != this.hovered) {
         this.hovered = hoveredNow;
         this.hoveredSince = this.host.nowMillis();
      }

      renderer.popClip();
      if (this.maxScroll > 0.0F) {
         Widgets.scrollbar(renderer, this.panelX + this.panelW - 5.0F, this.bodyTop, 2.0F,
            this.bodyBottom - this.bodyTop, this.scroll, this.maxScroll, context.theme);
      }
   }

   private float drawControl(GuiRenderer renderer, GuiRenderContext context, GuiSetting setting,
                             float y, float textY) {
      float right = this.controlRight();
      float maxValueWidth = this.panelW * 0.55F;
      Theme theme = context.theme;
      if (setting instanceof GuiSetting.Toggle) {
         boolean value = ((GuiSetting.Toggle)setting).get();
         Widgets.toggle(renderer, right - 18.0F, centerY(y, ROW_HEIGHT, TOGGLE_HEIGHT),
            18.0F, TOGGLE_HEIGHT, value, theme.accent, 0xFF3A3A46);
         return right - 18.0F;
      }
      if (setting instanceof GuiSetting.Keybind) {
         GuiSetting.Keybind bind = (GuiSetting.Keybind)setting;
         String text = bind == this.capturing ? "press key" : bind.display(context.keyNames);
         return this.drawValueField(renderer, theme, text, right, y, maxValueWidth,
            bind == this.capturing ? theme.accent : theme.text, false);
      }
      if (setting instanceof GuiSetting.Mode) {
         return this.drawValueField(renderer, theme, ((GuiSetting.Mode)setting).get(), right, y,
            maxValueWidth, theme.text, true);
      }
      if (setting instanceof GuiSetting.Number) {
         GuiSetting.Number number = (GuiSetting.Number)setting;
         float valueWidth = this.numberValueWidth(renderer, number);
         float barX = this.sliderLeft(valueWidth);
         float barY = centerY(y, ROW_HEIGHT, 3.0F);
         float width = this.sliderWidth();
         renderer.roundedRect(barX, barY, width, 3.0F, 1.5F, theme.rowHover);
         renderer.roundedRect(barX, barY, width * UiLayout.clamp(number.progress(), 0.0F, 1.0F),
            3.0F, 1.5F, theme.accent);
         renderer.circle(barX + width * UiLayout.clamp(number.progress(), 0.0F, 1.0F),
            y + ROW_HEIGHT / 2.0F, 3.0F, theme.accent);
         boolean editingValue = number == this.editingNumber;
         this.valueBackground(renderer, theme, right - valueWidth, y, valueWidth);
         drawRight(renderer, editingValue ? this.textBuffer + "|" : number.display(),
            right - 6.0F, textY, valueWidth - 12.0F, editingValue ? theme.accent : theme.text);
         return barX;
      }
      if (setting instanceof GuiSetting.Text) {
         GuiSetting.Text textSetting = (GuiSetting.Text)setting;
         String text = setting == this.editing ? this.textBuffer + "|" : textSetting.get();
         return this.drawValueField(renderer, theme, text.isEmpty() ? "..." : text, right, y,
            maxValueWidth, setting == this.editing ? theme.accent : theme.text, false);
      }
      if (setting instanceof GuiSetting.Color) {
         GuiSetting.Color color = (GuiSetting.Color)setting;
         float swatch = 22.0F;
         float swatchY = centerY(y, ROW_HEIGHT, 12.0F);
         renderer.roundedRect(right - swatch, swatchY, swatch, 12.0F, 2.0F, 0xFF202028);
         renderer.roundedRect(right - swatch + 1.0F, swatchY + 1.0F, swatch - 2.0F, 10.0F,
            2.0F, color.get());
         return drawRight(renderer, color.hex(), right - swatch - CONTROL_GAP, textY, maxValueWidth, theme.dim);
      }
      return this.drawValueField(renderer, theme, "Run", right, y, maxValueWidth, theme.accent, false);
   }

   private void valueBackground(GuiRenderer renderer, Theme theme, float left, float y, float width) {
      float top = centerY(y, ROW_HEIGHT, 18.0F);
      renderer.roundedRect(left, top, width, 18.0F, 3.0F, theme.rowHover);
      renderer.roundedRect(left + 1.0F, top + 1.0F, width - 2.0F, 16.0F, 2.0F, theme.panel);
   }

   private float drawValueField(GuiRenderer renderer, Theme theme, String text, float right,
                                float y, float maxWidth, int color, boolean dropdown) {
      float arrowWidth = dropdown ? 14.0F : 0.0F;
      float width = Math.min(maxWidth, Math.max(42.0F, renderer.textWidth(text) + 12.0F + arrowWidth));
      this.valueBackground(renderer, theme, right - width, y, width);
      drawRight(renderer, text, right - 6.0F - arrowWidth, centerY(y, ROW_HEIGHT, renderer.textHeight()),
         width - 12.0F - arrowWidth, color);
      if (dropdown) renderer.text("v", right - 10.0F, centerY(y, ROW_HEIGHT, renderer.textHeight()), theme.dim);
      return right - width;
   }

   private static float centerY(float top, float height, float contentHeight) {
      return top + (height - contentHeight) / 2.0F;
   }

   private static float drawRight(GuiRenderer renderer, String text, float right, float y,
                                  float maxWidth, int color) {
      String visible = renderer.trim(text, maxWidth);
      float left = right - renderer.textWidth(visible);
      renderer.text(visible, left, y, color);
      return left;
   }

   private float moduleHeaderTop() { return this.panelY + HEADER_HEIGHT + 6.0F; }

   private float moduleToggleY() {
      return centerY(this.moduleHeaderTop(), MODULE_HEADER_HEIGHT, TOGGLE_HEIGHT);
   }

   private float controlRight() { return this.panelX + this.panelW - 16.0F; }

   private float sliderWidth() { return Math.min(SLIDER_WIDTH, this.panelW * 0.25F); }

   private float numberValueWidth(GuiRenderer renderer, GuiSetting.Number number) {
      int rangeWidth = Math.max(renderer.textWidth(number.display(number.min)),
         renderer.textWidth(number.display(number.max)));
      String value = number == this.editingNumber ? this.textBuffer + "|" : number.display();
      return Math.min(this.panelW * 0.30F, Math.max(36.0F, Math.max(rangeWidth, renderer.textWidth(value)) + 12.0F));
   }

   private float sliderLeft(float valueWidth) {
      return this.controlRight() - valueWidth - CONTROL_GAP - this.sliderWidth();
   }

   private void drawAdvanced(GuiRenderer renderer, GuiRenderContext context,
                             float mouseX, float mouseY) {
      if (this.advancedCount() == 0) { return; }
      float y = this.advancedHeaderTop();
      if (y + 14.0F < this.bodyTop || y > this.bodyBottom) { return; }
      boolean hover = UiLayout.contains(mouseX, mouseY, this.panelX + 8.0F, y,
         this.panelW - 16.0F, 14.0F);
      String label = (this.advancedOpen ? "v Advanced (" : "> Advanced (") + this.advancedCount() + ")";
      renderer.pushClip(this.panelX, this.bodyTop, this.panelW, this.bodyBottom - this.bodyTop);
      renderer.text(label, this.panelX + 10.0F, centerY(y, 14.0F, renderer.textHeight()),
         hover ? context.theme.text : context.theme.dim);
      renderer.popClip();
   }

   private void drawModePopup(GuiRenderer renderer, GuiRenderContext context,
                              float mouseX, float mouseY) {
      if (this.openMode == null || this.modeBox == null) { return; }
      float width = 0.0F;
      for (String option : this.modeOptions) {
         width = Math.max(width, renderer.textWidth(option));
      }

      width = Math.min(this.panelW - 8.0F, Math.max(70.0F, width + 18.0F));
      int visibleRows = this.visibleModeRows();
      int maxOffset = this.modeOptions.size() - visibleRows;
      this.modeOffset = Math.min(this.modeOffset, maxOffset);
      float height = visibleRows * MODE_ROW_HEIGHT + 6.0F;
      float x = Math.max(this.panelX + 4.0F,
         Math.min(this.panelX + this.panelW - width - 4.0F, this.modeBox[0] + this.modeBox[2] - width));
      float y = this.modeBox[1] + this.modeBox[3] + 1.0F;
      if (y + height > this.panelY + this.panelH - 4.0F) {
         y = this.modeBox[1] - height - 1.0F;
      }
      y = Math.max(this.panelY + 4.0F, y);

      renderer.roundedRect(x, y, width, height, 3.0F, context.theme.panel);
      renderer.roundedRect(x, y, width, height, 3.0F, 0x33000000);
      this.modeOptionBoxes.clear();
      String selected = this.openMode.get();
      for (int index = 0; index < visibleRows; index++) {
         String option = this.modeOptions.get(this.modeOffset + index);
         float optionY = y + 3.0F + index * MODE_ROW_HEIGHT;
         boolean hover = UiLayout.contains(mouseX, mouseY, x, optionY, width, MODE_ROW_HEIGHT);
         if (hover) {
            renderer.roundedRect(x + 2.0F, optionY, width - 4.0F, 14.0F, 2.0F, context.theme.rowHover);
         }
         if (option.equals(selected)) {
            renderer.roundedRect(x + 2.0F, optionY, 2.0F, 14.0F, 1.0F, context.theme.accent);
         }
         Widgets.trimmed(renderer, option, x + 8.0F, centerY(optionY, 14.0F, renderer.textHeight()), width - 16.0F,
            option.equals(selected) ? context.theme.text : context.theme.dim);
         this.modeOptionBoxes.add(new float[]{x, optionY, width, MODE_ROW_HEIGHT});
      }
      if (maxOffset > 0) {
         Widgets.scrollbar(renderer, x + width - 4.0F, y + 3.0F, 2.0F,
            visibleRows * MODE_ROW_HEIGHT, this.modeOffset, maxOffset, context.theme);
      }
   }

   private int visibleModeRows() {
      int rows = Math.max(1, (int)((this.panelH - 14.0F) / MODE_ROW_HEIGHT));
      return Math.min(this.modeOptions.size(), rows);
   }

   public boolean mouseClicked(float mouseX, float mouseY, int button) {
      return mouseClicked(mouseX, mouseY, button, false);
   }

   @Override public boolean mouseClicked(float mouseX, float mouseY, int button, boolean doubleClick) {
      this.layout();
      if (button == 1 && this.capturing == null) {
         if (this.openMode != null) {
            for (int index = 0; index < this.modeOptionBoxes.size(); index++) {
               float[] box = this.modeOptionBoxes.get(index);
               if (UiLayout.contains(mouseX, mouseY, box[0], box[1], box[2], box[3])) {
                  this.host.copyText(this.modeOptions.get(this.modeOffset + index));
                  return true;
               }
            }
            return true;
         }
         if (mouseY >= this.bodyTop && mouseY <= this.bodyBottom) {
            for (int index = 0; index < this.rowBoxes.size(); index++) {
               float[] box = this.rowBoxes.get(index);
               if (!UiLayout.contains(mouseX, mouseY, box[0], box[1], box[2], box[3])) continue;
               GuiSetting setting = this.boxRows.get(index);
               float valueLeft = this.controlLefts.getOrDefault(setting, this.controlRight());
               this.host.copyText(mouseX < valueLeft ? setting.label : this.copyValue(setting));
               return true;
            }
         }
         return this.host.copyTextAt(mouseX, mouseY);
      }
      if (this.openMode != null) {
         for (int index = 0; index < this.modeOptionBoxes.size(); index++) {
            float[] box = this.modeOptionBoxes.get(index);
            if (UiLayout.contains(mouseX, mouseY, box[0], box[1], box[2], box[3])) {
               this.openMode.set(this.modeOptions.get(this.modeOffset + index));
               this.openMode = null;
               this.modeBox = null;
               this.modeOptionBoxes.clear();
               this.host.save();
               this.rebuildRows();
               this.layout();
               return true;
            }
         }

         this.openMode = null;
         this.modeBox = null;
         this.modeOptionBoxes.clear();
         return true;
      }

      if (this.capturing != null) {
         this.capturing.set(button >= 0 ? Keybinds.mouse(button) : Keybinds.NONE);
         this.capturing = null;
         this.host.save();
         return true;
      }

      if (button != 0) { return false; }

      if (this.editing != null || this.editingNumber != null) {
         if (this.editingNumber != null && this.overNumberValue(this.editingNumber, mouseX, mouseY)) {
            return true;
         }
         this.commitText();
      }

      if (UiLayout.contains(mouseX, mouseY, this.panelX + 6.0F, this.panelY + 4.0F, 16.0F, 12.0F)) {
         this.host.back();
         return true;
      }

      if (this.module != null && this.module.canToggle() && UiLayout.contains(mouseX, mouseY, this.panelX + this.panelW - 32.0F,
         this.moduleToggleY(), 18.0F, TOGGLE_HEIGHT)) {
         this.module.toggle();
         this.host.save();
         return true;
      }

      if (mouseY < this.bodyTop || mouseY > this.bodyBottom) { return true; }
      if (this.advancedCount() > 0 && UiLayout.contains(mouseX, mouseY, this.panelX + 8.0F,
         this.advancedHeaderTop(), this.panelW - 16.0F, 14.0F)) {
         this.advancedOpen = !this.advancedOpen;
         this.commitText();
         this.rebuildRows();
         this.layout();
         return true;
      }

      for (int index = 0; index < this.rowBoxes.size(); index++) {
         float[] box = this.rowBoxes.get(index);
         if (!UiLayout.contains(mouseX, mouseY, box[0], box[1], box[2], box[3])) { continue; }
         GuiSetting setting = this.boxRows.get(index);
         if (setting instanceof GuiSetting.Toggle) {
            ((GuiSetting.Toggle)setting).set(!((GuiSetting.Toggle)setting).get());
            this.host.save();
            this.rebuildRows();
            this.layout();
         } else if (setting instanceof GuiSetting.Number) {
            GuiSetting.Number number = (GuiSetting.Number)setting;
            float valueWidth = this.numberValueWidth(this.host.renderer(), number);
            float barX = this.sliderLeft(valueWidth);
            if (doubleClick && mouseX >= this.controlRight() - valueWidth && mouseX <= this.controlRight()) {
               this.editingNumber = number;
               this.textBuffer = number.integer ? Long.toString((long)number.get()) : Double.toString(number.get());
               this.replaceNumberOnType = true;
            } else if (mouseX >= barX && mouseX <= barX + this.sliderWidth()) {
               this.dragging = number;
               this.updateSlider(number, mouseX);
            }
         } else if (setting instanceof GuiSetting.Mode) {
            this.openMode = (GuiSetting.Mode)setting;
            this.modeOptions.clear();
            this.modeOptions.addAll(this.openMode.options());
            this.modeOffset = 0;
            this.modeBox = new float[]{box[0], box[1], box[2], box[3]};
            this.modeOptionBoxes.clear();
         } else if (setting instanceof GuiSetting.Keybind) {
            this.capturing = (GuiSetting.Keybind)setting;
         } else if (setting instanceof GuiSetting.Text) {
            this.commitText();
            this.editing = (GuiSetting.Text)setting;
            this.textBuffer = this.editing.get();
         } else if (setting instanceof GuiSetting.Color) {
            ((GuiSetting.Color)setting).activate();
            this.host.save();
         } else if (setting instanceof GuiSetting.Action) {
            ((GuiSetting.Action)setting).run();
            this.host.save();
            this.rebuildRows();
            this.layout();
         }

         return true;
      }

      this.commitText();
      return true;
   }

   private void updateSlider(GuiSetting.Number number, float mouseX) {
      float barX = this.sliderLeft(this.numberValueWidth(this.host.renderer(), number));
      number.setProgress((mouseX - barX) / this.sliderWidth());
   }

   private String copyValue(GuiSetting setting) {
      if (setting instanceof GuiSetting.Text text) return text == this.editing ? this.textBuffer : text.get();
      if (setting instanceof GuiSetting.Number number) return number == this.editingNumber ? this.textBuffer : number.display();
      if (setting instanceof GuiSetting.Mode mode) return mode.get();
      if (setting instanceof GuiSetting.Keybind keybind) return keybind.display(this.host.keyNames());
      if (setting instanceof GuiSetting.Color color) return color.hex();
      if (setting instanceof GuiSetting.Toggle toggle) return toggle.get() ? "On" : "Off";
      return setting.label;
   }

   private boolean overNumberValue(GuiSetting.Number number, float mouseX, float mouseY) {
      if (mouseY < this.bodyTop || mouseY > this.bodyBottom) { return false; }
      int index = this.boxRows.indexOf(number);
      if (index < 0) { return false; }
      float width = this.numberValueWidth(this.host.renderer(), number);
      return UiLayout.contains(mouseX, mouseY, this.controlRight() - width,
         this.rowBoxes.get(index)[1], width, ROW_HEIGHT);
   }

   public void mouseDragged(float mouseX, float mouseY, int button) {
      if (this.dragging != null) { this.updateSlider(this.dragging, mouseX); }
   }

   public void mouseReleased(float mouseX, float mouseY, int button) {
      if (this.dragging != null) {
         this.dragging = null;
         this.host.save();
      }
   }

   public boolean keyPressed(char typedChar, int keyCode) {
      return keyPressed(typedChar, keyCode, keyCode);
   }

   @Override public boolean keyPressed(char typedChar, int keyCode, int bindingKey) {
      if (this.openMode != null && keyCode == 1) {
         this.openMode = null;
         this.modeBox = null;
         this.modeOptionBoxes.clear();
         return true;
      }

      if (this.capturing != null) {
         if (bindingKey == Keybinds.NONE && keyCode != 1) { return true; }
         this.capturing.set(keyCode == 1 ? Keybinds.NONE : bindingKey);
         this.capturing = null;
         this.host.save();
         return true;
      }

      if (this.editing != null || this.editingNumber != null) {
         if (keyCode == 1) {
            this.editing = null;
            this.editingNumber = null;
            this.textBuffer = "";
         } else if (keyCode == 14) {
            if (this.editingNumber != null && this.replaceNumberOnType) {
               this.textBuffer = "";
               this.replaceNumberOnType = false;
            } else if (!this.textBuffer.isEmpty()) {
               this.textBuffer = this.textBuffer.substring(0, this.textBuffer.length() - 1);
            }
         } else if (keyCode == 28 || keyCode == 156) {
            this.commitText();
         } else if (this.editingNumber != null) {
            if ((typedChar >= '0' && typedChar <= '9') || typedChar == '-'
               || (typedChar == '.' && !this.editingNumber.integer)) {
               if (this.replaceNumberOnType) { this.textBuffer = ""; }
               this.replaceNumberOnType = false;
               if (this.textBuffer.length() < 24) { this.textBuffer += typedChar; }
            }
         } else if (typedChar >= ' ' && this.editing.accepts(typedChar)
            && this.textBuffer.length() < this.editing.maxLength) {
            this.textBuffer = this.textBuffer + typedChar;
         }

         return true;
      }

      if (keyCode == 1) {
         this.commitText();
         this.host.back();
         return true;
      }

      return false;
   }

   public void mouseScrolled(float delta) {
      if (this.openMode != null) {
         int maxOffset = this.modeOptions.size() - this.visibleModeRows();
         if (maxOffset > 0 && delta != 0.0F) {
            int rows = Math.max(1, Math.round(Math.abs(delta) / 120.0F));
            this.modeOffset = (int)UiLayout.clamp(this.modeOffset - Math.signum(delta) * rows, 0, maxOffset);
            return;
         }
         this.openMode = null;
         this.modeBox = null;
         this.modeOptionBoxes.clear();
      }
      if (this.maxScroll > 0.0F) {
         this.scroll = Math.max(0.0F, Math.min(this.maxScroll, this.scroll - delta / 12.0F));
         this.layout();
      }
   }

   public void onClosed() {
      this.commitText();
   }

   private void commitText() {
      if (this.editing != null) {
         this.editing.set(this.textBuffer);
         this.editing = null;
         this.textBuffer = "";
         this.host.save();
      }
      if (this.editingNumber != null) {
         GuiSetting.Number number = this.editingNumber;
         this.editingNumber = null;
         String input = this.textBuffer;
         this.textBuffer = "";
         try {
            double value = Double.parseDouble(input);
            if (Double.isFinite(value) && value != number.get()) {
               number.set(value);
               this.host.save();
            }
         } catch (NumberFormatException ignored) {
            // An empty or incomplete edit leaves the existing value in place.
         }
      }
   }

   public float panelX() { return this.panelX; }
   public float panelY() { return this.panelY; }
   public float panelWidth() { return this.panelW; }
   public float panelHeight() { return this.panelH; }
   public float bodyTop() { return this.bodyTop; }
   public float bodyBottom() { return this.bodyBottom; }
   public float advancedHeaderY() { return this.advancedHeaderTop(); }
   public List<float[]> rowHitboxes() { return this.rowBoxes; }
   public List<float[]> modeOptionHitboxes() { return this.modeOptionBoxes; }
   public List<GuiSetting> visibleRows() { return this.rows; }
   public GuiModule module() { return this.module; }
   public boolean advancedOpen() { return this.advancedOpen; }
}
