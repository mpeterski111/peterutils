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
 * <p>Content-sized dark panels with a module summary, searchable settings,
 * grouped controls and full-width text fields and sliders.</p>
 */
public final class SettingsScreen extends PortableScreen {
   private static final float ROW_HEIGHT = 38.0F;
   private static final float ROW_GAP = 6.0F;
   private static final float HEADER_HEIGHT = 28.0F;
   private static final float CONTROL_GAP = 8.0F;
   private static final float TOGGLE_HEIGHT = 9.0F;
   private static final float MODULE_HEADER_HEIGHT = 66.0F;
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
   private String query = "";
   private boolean searchFocused;
   private float naturalPanelHeight;
   private final List<float[]> sectionBoxes = new ArrayList<>();
   private final List<String> sectionLabels = new ArrayList<>();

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
         if (!matchesQuery(setting)) continue;
         if (!setting.isAdvanced() || this.advancedOpen || !this.query.isEmpty()) { this.rows.add(setting); }
      }
      this.rows.sort(java.util.Comparator.comparingInt(setting -> setting.isAdvanced() ? 2 : setting instanceof GuiSetting.Action ? 1 : 0));
   }

   private boolean matchesQuery(GuiSetting setting) {
      return this.query.isEmpty() || (setting.label + " " + setting.description())
         .toLowerCase(java.util.Locale.ROOT).contains(this.query.toLowerCase(java.util.Locale.ROOT));
   }

   private float rowHeight(GuiSetting setting) {
      return setting instanceof GuiSetting.Text ? 58.0F : setting instanceof GuiSetting.Number ? 54.0F : ROW_HEIGHT;
   }

   private float regularContentHeight() {
      float height = 0; boolean general = false, actions = false;
      for (GuiSetting setting : this.rows) {
         if (setting.isAdvanced()) continue;
         if (setting instanceof GuiSetting.Action) { if (!actions) { height += 24; actions = true; } }
         else if (!general) { height += 24; general = true; }
         height += this.rowHeight(setting) + ROW_GAP;
      }
      return height;
   }

   private void layout() {
      float vw = this.host.viewport().virtualWidth;
      float vh = this.host.viewport().virtualHeight;
      this.panelW = Math.min(vw - 24.0F, Math.max(340.0F, Math.min(560.0F, vw * 0.80F)));
      float content = this.regularContentHeight() + (this.advancedCount() > 0 ? 24 : 0);
      for (GuiSetting setting : this.rows) if (setting.isAdvanced()) content += this.rowHeight(setting) + ROW_GAP;
      if (this.query.isEmpty() || this.naturalPanelHeight == 0) this.naturalPanelHeight = Math.max(260, content + 154);
      this.panelH = Math.min(vh - 24.0F, Math.min(vh * 0.90F, this.naturalPanelHeight));
      this.panelX = (vw - this.panelW) / 2.0F;
      this.panelY = (vh - this.panelH) / 2.0F;
      this.bodyTop = this.moduleHeaderTop() + MODULE_HEADER_HEIGHT + 38.0F;
      this.bodyBottom = this.panelY + this.panelH - 12.0F;
      float viewport = Math.max(1.0F, this.bodyBottom - this.bodyTop);
      this.maxScroll = Math.max(0.0F, content - viewport);
      this.scroll = Math.max(0.0F, Math.min(this.maxScroll, this.scroll));
      this.layoutRows();
   }

   private int advancedCount() {
      int count = 0;
      for (GuiSetting setting : this.settings) {
         if (setting.isVisible() && setting.isAdvanced() && matchesQuery(setting)) { count++; }
      }

      return count;
   }

   private float advancedHeaderTop() {
      return this.bodyTop - this.scroll + this.regularContentHeight();
   }

   private void layoutRows() {
      this.rowBoxes.clear();
      this.boxRows.clear();
      this.sectionBoxes.clear(); this.sectionLabels.clear();
      float y = this.bodyTop - this.scroll;
      float advancedTop = this.advancedHeaderTop() + 24.0F;
      boolean general = false, actions = false;
      for (GuiSetting setting : this.rows) {
         if (setting.isAdvanced()) y = Math.max(y, advancedTop);
         else if (setting instanceof GuiSetting.Action) {
            if (!actions) { section("Actions", y); y += 24; actions = true; }
         } else if (!general) { section("Configuration", y); y += 24; general = true; }
         float height = this.rowHeight(setting);
         if (y + height >= this.bodyTop - 2.0F && y <= this.bodyBottom + 2.0F) {
            this.rowBoxes.add(new float[]{this.panelX + 16.0F, y, this.panelW - 32.0F, height});
            this.boxRows.add(setting);
         }

         y += height + ROW_GAP;
      }
   }

   private void section(String label, float y) {
      this.sectionBoxes.add(new float[]{this.panelX + 18, y, this.panelW - 36, 24});
      this.sectionLabels.add(label);
   }

   public void render(GuiRenderContext context, float mouseX, float mouseY) {
      this.layout();
      Theme theme = context.theme;
      GuiRenderer renderer = context.renderer;
      renderer.background(theme);
      renderer.beginFrame(context.viewport);

      renderer.roundedRect(this.panelX - 3, this.panelY + 5, this.panelW + 6, this.panelH + 3, 12, 0x55000000);
      renderer.roundedRect(this.panelX, this.panelY, this.panelW, this.panelH, 10, theme.rowHover);
      renderer.roundedRect(this.panelX + 1, this.panelY + 1, this.panelW - 2, this.panelH - 2, 9, theme.panel);
      boolean backHover = UiLayout.contains(mouseX, mouseY, this.panelX + 6.0F,
         this.panelY + 4.0F, 20.0F, 20.0F);
      renderer.roundedRect(this.panelX + 6.0F, this.panelY + 4.0F, 20.0F, 20.0F, 5.0F,
         backHover ? theme.rowHover : theme.header);
      float headerTextY = centerY(this.panelY, HEADER_HEIGHT, renderer.textHeight());
      renderer.text("<", this.panelX + 13.0F, headerTextY, theme.text);

      Widgets.trimmed(renderer, context.branding.title + (this.module == null ? "" : " / " + this.module.category),
         this.panelX + 34, headerTextY, this.panelW - 136, theme.dim);

      if (this.module != null) {
         renderer.roundedRect(this.panelX + 12, this.moduleHeaderTop(), this.panelW - 24, MODULE_HEADER_HEIGHT, 7, theme.header);
         Widgets.icon(renderer, this.host.adapter().iconProvider(), this.module, this.panelX + 24,
            centerY(this.moduleHeaderTop(), MODULE_HEADER_HEIGHT, 32), 32, theme.accent);
         String title = renderer.trim(this.module.name, (this.panelW - 94) / 1.4F);
         renderer.scaledText(title, this.panelX + 70, this.moduleHeaderTop() + 15, 1.4F, theme.text);
         Widgets.trimmed(renderer, this.module.description, this.panelX + 70,
            this.moduleHeaderTop() + 38, this.panelW - 94, theme.dim);
         if (this.module.canToggle()) {
            renderer.text(this.module.isEnabled() ? "Enabled" : "Disabled", this.panelX + this.panelW - 92,
               headerTextY, this.module.isEnabled() ? theme.accent : theme.dim);
            Widgets.toggle(renderer, this.panelX + this.panelW - 38, this.moduleToggleY(),
               24, 12, this.module.isEnabled(), theme.accent, theme.rowHover);
         }
      }

      renderer.text("Settings", this.panelX + 18, centerY(this.bodyTop - 30, 22, renderer.textHeight()), theme.text);
      float searchWidth = Math.min(180, this.panelW * 0.48F);
      float searchX = this.panelX + this.panelW - 16 - searchWidth;
      renderer.roundedRect(searchX, this.bodyTop - 30, searchWidth, 22, 5, this.searchFocused ? theme.accent : theme.rowHover);
      renderer.roundedRect(searchX + 1, this.bodyTop - 29, searchWidth - 2, 20, 4, theme.header);
      Widgets.trimmed(renderer, this.query.isEmpty() && !this.searchFocused ? "Search settings..." : this.query + (this.searchFocused ? "|" : ""),
         searchX + 8, centerY(this.bodyTop - 30, 22, renderer.textHeight()), searchWidth - 16, this.query.isEmpty() ? theme.dim : theme.text);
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
      for (int index = 0; index < this.sectionBoxes.size(); index++) {
         float[] box = this.sectionBoxes.get(index);
         renderer.text(this.sectionLabels.get(index), box[0], box[1] + 6, context.theme.dim);
      }
      if (this.rows.isEmpty()) renderer.text(this.query.isEmpty() ? "No settings for this module." : "No matching settings.",
         this.panelX + 18, this.bodyTop + 14, context.theme.dim);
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
         renderer.roundedRect(box[0], y, box[2], box[3], 6.0F, context.theme.rowHover);
         renderer.roundedRect(box[0] + 1, y + 1, box[2] - 2, box[3] - 2, 5.0F, fill);
         float textY = setting instanceof GuiSetting.Text ? y + 8
            : centerY(y, setting instanceof GuiSetting.Number ? 26 : box[3], renderer.textHeight());
         float controlLeft = this.drawControl(renderer, context, setting, y, textY);
         this.controlLefts.put(setting, controlLeft);
         float labelX = box[0] + 12.0F;
         float labelWidth = (setting instanceof GuiSetting.Text ? this.controlRight() : controlLeft - CONTROL_GAP) - labelX;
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
      float maxValueWidth = this.panelW * 0.46F;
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
         float barY = y + 40;
         float width = this.sliderWidth();
         renderer.roundedRect(barX, barY, width, 3.0F, 1.5F, theme.rowHover);
         renderer.roundedRect(barX, barY, width * UiLayout.clamp(number.progress(), 0.0F, 1.0F),
            3.0F, 1.5F, theme.accent);
         renderer.circle(barX + width * UiLayout.clamp(number.progress(), 0.0F, 1.0F),
            barY + 1.5F, 3.5F, theme.accent);
         boolean editingValue = number == this.editingNumber;
         this.valueBackground(renderer, theme, right - valueWidth, y - 6, valueWidth);
         drawRight(renderer, editingValue ? this.textBuffer + "|" : number.display(),
            right - 6.0F, textY, valueWidth - 12.0F, editingValue ? theme.accent : theme.text);
         return right - valueWidth;
      }
      if (setting instanceof GuiSetting.Text) {
         GuiSetting.Text textSetting = (GuiSetting.Text)setting;
         String text = setting == this.editing ? this.textBuffer + "|" : textSetting.get();
         float left = this.panelX + 28;
         renderer.roundedRect(left, y + 24, right - left, 24, 4, theme.header);
         Widgets.trimmed(renderer, text.isEmpty() ? "Enter a value..." : text, left + 8,
            centerY(y + 24, 24, renderer.textHeight()), right - left - 16, setting == this.editing ? theme.accent : theme.text);
         return left;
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
      return this.drawValueField(renderer, theme, "Run  >", right, y, maxValueWidth, theme.accent, false);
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

   private float moduleToggleY() { return centerY(this.panelY, HEADER_HEIGHT, 12); }

   private float controlRight() { return this.panelX + this.panelW - 28.0F; }

   private float sliderWidth() { return this.panelW - 56; }

   private float numberValueWidth(GuiRenderer renderer, GuiSetting.Number number) {
      int rangeWidth = Math.max(renderer.textWidth(number.display(number.min)),
         renderer.textWidth(number.display(number.max)));
      String value = number == this.editingNumber ? this.textBuffer + "|" : number.display();
      return Math.min(this.panelW * 0.30F, Math.max(36.0F, Math.max(rangeWidth, renderer.textWidth(value)) + 12.0F));
   }

   private float sliderLeft(float valueWidth) {
      return this.panelX + 28;
   }

   private void drawAdvanced(GuiRenderer renderer, GuiRenderContext context,
                             float mouseX, float mouseY) {
      if (this.advancedCount() == 0) { return; }
      float y = this.advancedHeaderTop();
      if (y + 14.0F < this.bodyTop || y > this.bodyBottom) { return; }
      boolean hover = UiLayout.contains(mouseX, mouseY, this.panelX + 8.0F, y,
         this.panelW - 16.0F, 14.0F);
      String label = (this.advancedOpen || !this.query.isEmpty() ? "v Advanced (" : "> Advanced (") + this.advancedCount() + ")";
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
               boolean label = setting instanceof GuiSetting.Text ? mouseY < box[1] + 24
                  : setting instanceof GuiSetting.Number && mouseY >= box[1] + 28 ? false : mouseX < valueLeft;
               this.host.copyText(label ? setting.label : this.copyValue(setting));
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

      float searchWidth = Math.min(180, this.panelW * 0.48F);
      if (UiLayout.contains(mouseX, mouseY, this.panelX + this.panelW - 16 - searchWidth, this.bodyTop - 30, searchWidth, 22)) {
         this.searchFocused = true;
         return true;
      }
      this.searchFocused = false;

      if (UiLayout.contains(mouseX, mouseY, this.panelX + 6.0F, this.panelY + 4.0F, 20.0F, 20.0F)) {
         this.host.back();
         return true;
      }

      if (this.module != null && this.module.canToggle() && UiLayout.contains(mouseX, mouseY, this.panelX + this.panelW - 96.0F,
         this.panelY + 4, 84, 20)) {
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
            if (doubleClick && mouseY <= box[1] + 27 && mouseX >= this.controlRight() - valueWidth && mouseX <= this.controlRight()) {
               this.editingNumber = number;
               this.textBuffer = number.integer ? Long.toString((long)number.get()) : Double.toString(number.get());
               this.replaceNumberOnType = true;
            } else if (mouseY >= box[1] + 29 && mouseX >= barX && mouseX <= barX + this.sliderWidth()) {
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
         this.rowBoxes.get(index)[1], width, 27);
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
      if (this.searchFocused) {
         if (keyCode == 1 || keyCode == 28) this.searchFocused = false;
         else if (keyCode == 14 && !this.query.isEmpty()) this.query = this.query.substring(0, this.query.length() - 1);
         else if (typedChar >= ' ' && this.query.length() < 64) this.query += typedChar;
         this.scroll = 0;
         this.rebuildRows(); this.layout();
         return true;
      }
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
