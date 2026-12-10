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
import com.carnage.modernui.core.ClipboardText;
import com.carnage.modernui.core.TextCommand;
import com.carnage.modernui.input.Keybinds;
import com.carnage.modernui.themes.Theme;
import java.util.ArrayList;
import java.util.List;

/**
 * Portable module settings screen.
 *
 * <p>Compact dark module settings with a pink header, smooth text and paired sliders.</p>
 */
public final class SettingsScreen extends PortableScreen {
   private static final float ROW_HEIGHT = 30.0F;
   private static final float ROW_GAP = 0.0F;
   private static final float CONTROL_GAP = 8.0F;
   private static final float MODE_ROW_HEIGHT = 24.0F;
   private int accent = 0xFFE86098;
   private static final int BODY = 0xFF141414;
   private static final int TEXT = 0xFF909090;
   private static final int LINE = 0xFF282828;
   private static final int DARK = 0xFF202020;

   private final GuiModule module;
   private final List<GuiSetting> settings = new ArrayList<GuiSetting>();
   private final List<GuiSetting> rows = new ArrayList<GuiSetting>();
   private final List<GuiSetting> boxRows = new ArrayList<GuiSetting>();
   private final List<float[]> rowBoxes = new ArrayList<float[]>();
   private final HoverFade hovers = new HoverFade();
   private final java.util.Map<GuiSetting, Float> controlLefts = new java.util.IdentityHashMap<>();
   private final java.util.Map<GuiSetting.Number, float[]> numberBoxes = new java.util.IdentityHashMap<>();
   private final java.util.Map<GuiSetting.Number, GuiSetting.Range> ranges = new java.util.IdentityHashMap<>();

   private boolean advancedOpen;
   private float scroll;
   private float maxScroll;
   private float panelX;
   private float panelY;
   private float panelW;
   private float panelH;
   private float bodyTop;
   private float bodyBottom;

   private float contentX;
   private float contentW;
   private GuiSetting.Number dragging;
   private GuiSetting.Range draggingRange;
   private GuiSetting.Keybind capturing;
   private GuiSetting.Text editing;
   private GuiSetting.Number editingNumber;
   private boolean replaceNumberOnType;
   private String textBuffer = "";
   private boolean textSelected;
   private GuiSetting.Mode openMode;
   private float[] modeBox;
   private final List<float[]> modeOptionBoxes = new ArrayList<float[]>();
   private final List<String> modeOptions = new ArrayList<String>();
   private int modeOffset;
   private GuiSetting hovered;
   private long hoveredSince;
   private boolean headerMenu;
   private final List<float[]> headerMenuBoxes = new ArrayList<>();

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
      for (int i = 0; i < this.settings.size(); i++) {
         GuiSetting setting = this.settings.get(i);
         if (setting instanceof GuiSetting.Number lower && i + 1 < this.settings.size()
            && this.settings.get(i + 1) instanceof GuiSetting.Number upper && lower.isVisible() && upper.isVisible()) {
            String label = rangeLabel(lower, upper);
            if (label != null) {
               setting = this.ranges.computeIfAbsent(lower, key -> new GuiSetting.Range(label, lower, upper));
               i++;
            }
         }
         if (setting.isVisible() && (!setting.isAdvanced() || this.advancedOpen)) this.rows.add(setting);
      }
      this.rows.sort(java.util.Comparator.comparing(GuiSetting::isAdvanced));
   }

   private static String rangeLabel(GuiSetting.Number lower, GuiSetting.Number upper) {
      if (lower.min != upper.min || lower.max != upper.max || lower.integer != upper.integer
         || !lower.suffix.equals(upper.suffix) || lower.isAdvanced() != upper.isAdvanced()) return null;
      for (String[] prefix : new String[][]{{"Min ", "Max "}, {"Minimum ", "Maximum "}}) {
         if (lower.label.startsWith(prefix[0]) && upper.label.startsWith(prefix[1])) {
            String label = lower.label.substring(prefix[0].length());
            if (label.equals(upper.label.substring(prefix[1].length()))) return label;
         }
      }
      return null;
   }

   private float rowHeight(GuiSetting setting) {
      if (setting instanceof GuiSetting.Number || setting instanceof GuiSetting.Range) return 52;
      if (setting instanceof GuiSetting.Text) return 54;
      if (setting instanceof GuiSetting.Mode) return 36;
      return ROW_HEIGHT;
   }

   private float regularContentHeight() {
      float height = 0;
      for (GuiSetting setting : this.rows) {
         if (setting.isAdvanced()) continue;
         height += this.rowHeight(setting) + ROW_GAP;
      }
      return height;
   }

   private void layout() {
      float vw = this.host.viewport().virtualWidth;
      float vh = this.host.viewport().virtualHeight;
      this.panelW = Math.min(vw - 16, 217);
      float content = this.regularContentHeight() + (this.advancedCount() > 0 ? 20 : 0);
      for (GuiSetting setting : this.rows) if (setting.isAdvanced()) content += this.rowHeight(setting);
      this.panelH = Math.min(vh - 16, Math.max(66, content + 40));
      this.panelX = (vw - this.panelW) / 2;
      this.panelY = (vh - this.panelH) / 2;
      this.contentX = this.panelX;
      this.contentW = this.panelW;
      this.bodyTop = this.panelY + 35;
      this.bodyBottom = this.panelY + this.panelH - 4;
      this.maxScroll = Math.max(0, content - Math.max(1, this.bodyBottom - this.bodyTop));
      this.scroll = Math.max(0, Math.min(this.maxScroll, this.scroll));
      this.layoutRows();
   }

   private int advancedCount() {
      int count = 0;
      for (GuiSetting setting : this.settings) {
         if (setting.isVisible() && setting.isAdvanced()) { count++; }
      }

      return count;
   }

   private float advancedHeaderTop() {
      return this.bodyTop - this.scroll + this.regularContentHeight();
   }

   private void layoutRows() {
      this.rowBoxes.clear();
      this.boxRows.clear();
      float y = this.bodyTop - this.scroll;
      float advancedTop = this.advancedHeaderTop() + 20.0F;
      for (GuiSetting setting : this.rows) {
         if (setting.isAdvanced()) y = Math.max(y, advancedTop);
         float height = this.rowHeight(setting);
         if (y + height >= this.bodyTop - 2.0F && y <= this.bodyBottom + 2.0F) {
            this.rowBoxes.add(new float[]{this.contentX, y, this.contentW, height});
            this.boxRows.add(setting);
         }

         y += height + ROW_GAP;
      }
   }

   public void render(GuiRenderContext context, float mouseX, float mouseY) {
      this.layout();
      this.accent = 0xFF000000 | this.host.settingsAccent() & 0xFFFFFF;
      Theme theme = context.theme;
      GuiRenderer renderer = context.renderer;
      renderer.settingsFont();
      renderer.background(theme);
      renderer.beginFrame(context.viewport);
      renderer.roundedRect(this.panelX, this.panelY, this.panelW, this.panelH, 0, BODY);
      renderer.roundedRect(this.panelX, this.panelY, this.panelW, 35, 0, this.accent);
      int titleInk = com.carnage.modernui.core.ColorUtil.headerInk(this.accent, 0xFF30232B);
      if (this.module != null && this.module.canToggle() && !this.module.isEnabled())
         titleInk = (titleInk & 0xFFFFFF) | 0x99000000;
      Widgets.trimmed(renderer, this.capturing != null ? "Press a key..." : this.module == null ? "Settings" : this.module.name,
         this.panelX + 9, centerY(this.panelY, 35, renderer.textHeight()), this.panelW - 69, titleInk);
      float iconX = this.panelX + this.panelW - 56;
      renderer.roundedRect(iconX, this.panelY + 5, 20, 20, 3, this.firstBind() == null ? 0x22FFFFFF : 0x44FFFFFF);
      renderer.roundedRect(iconX + 6, this.panelY + 9, 8, 11, 2, com.carnage.modernui.core.ColorUtil.headerInk(this.accent, 0xFF4D293B));
      renderer.roundedRect(iconX + 7, this.panelY + 10, 6, 9, 1, this.accent);
      renderer.roundedRect(iconX + 9, this.panelY + 10, 2, 4, 0, com.carnage.modernui.core.ColorUtil.headerInk(this.accent, 0xFF4D293B));
      for (int dot = 0; dot < 3; dot++) renderer.circle(this.panelX + this.panelW - 19, this.panelY + 10 + dot * 6, 1.4F, com.carnage.modernui.core.ColorUtil.headerInk(this.accent, 0xFF4D293B));
      this.drawRows(renderer, context, mouseX, mouseY);
      this.drawAdvanced(renderer, context, mouseX, mouseY);
      this.drawModePopup(renderer, context, mouseX, mouseY);
      this.drawHeaderMenu(renderer, mouseX, mouseY);
      if (this.module != null && this.module.canToggle() && this.overModuleName(mouseX, mouseY)
         && !this.headerMenu && this.openMode == null && this.capturing == null)
         Widgets.tooltip(renderer, "Click to " + (this.module.isEnabled() ? "disable " : "enable ") + this.module.name,
            mouseX, mouseY, context.viewport.virtualWidth, context.viewport.virtualHeight, theme);
      else if (this.hovered != null && !this.hovered.description().isEmpty()
         && this.openMode == null && this.capturing == null && this.host.nowMillis() - this.hoveredSince > 350)
         Widgets.tooltip(renderer, this.hovered.description(), mouseX, mouseY,
            context.viewport.virtualWidth, context.viewport.virtualHeight, theme);
      renderer.endFrame();
   }

   private void drawRows(GuiRenderer renderer, GuiRenderContext context,
                         float mouseX, float mouseY) {
      this.controlLefts.clear();
      this.numberBoxes.clear();
      renderer.pushClip(this.contentX, this.bodyTop, this.contentW, this.bodyBottom - this.bodyTop);
      if (this.rows.isEmpty()) renderer.text("No settings",
         this.contentX + 8, this.bodyTop + 14, TEXT);
      GuiSetting hoveredNow = null;
      for (int index = 0; index < this.rowBoxes.size(); index++) {
         GuiSetting setting = this.boxRows.get(index);
         float[] box = this.rowBoxes.get(index);
         float y = box[1];
         boolean hover = mouseY >= this.bodyTop && mouseY <= this.bodyBottom
            && UiLayout.contains(mouseX, mouseY, box[0], y, box[2], box[3]);
         if (hover) { hoveredNow = setting; }
         float fade = this.hovers.update("setting:" + setting.id, hover, context.deltaSeconds);
         int fill = com.carnage.modernui.core.ColorUtil.mix(BODY, 0xFF191919, fade);
         if (hover) renderer.roundedRect(box[0], y, box[2], box[3], 0, fill);
         boolean numeric = setting instanceof GuiSetting.Number || setting instanceof GuiSetting.Range;
         if (numeric) renderer.roundedRect(box[0] + 8, y, box[2] - 20, 1, 0, LINE);
         float textY = numeric ? y + 13 : setting instanceof GuiSetting.Text ? y + 6 : centerY(y, box[3], renderer.textHeight());
         float controlLeft = this.drawControl(renderer, context, setting, y, textY);
         this.controlLefts.put(setting, controlLeft);
         float labelX = box[0] + 8;
         float labelWidth = (setting instanceof GuiSetting.Text ? this.controlRight() : controlLeft - CONTROL_GAP) - labelX;
         if (labelWidth > 0 && !(setting instanceof GuiSetting.Mode) && !(setting instanceof GuiSetting.Action)) {
            if (numeric) renderer.scaledText(renderer.trim(setting.label, labelWidth / 0.85F), labelX, textY, 0.85F, TEXT);
            else Widgets.trimmed(renderer, setting.label, labelX, textY, labelWidth, TEXT);
         }
      }

      if (hoveredNow != this.hovered) {
         this.hovered = hoveredNow;
         this.hoveredSince = this.host.nowMillis();
      }

      renderer.popClip();
      if (this.maxScroll > 0.0F) {
         drawScrollbar(renderer, this.panelX + this.panelW - 3, this.bodyTop,
            this.bodyBottom - this.bodyTop, this.scroll, this.maxScroll);
      }
   }

   private float drawControl(GuiRenderer renderer, GuiRenderContext context, GuiSetting setting, float y, float textY) {
      float right = this.controlRight();
      if (setting instanceof GuiSetting.Toggle toggle) {
         drawToggle(renderer, right - 23, centerY(y, 30, 12), toggle.get());
         return right - 23;
      }
      if (setting instanceof GuiSetting.Keybind bind) {
         return drawRight(renderer, bind == this.capturing ? "press key" : bind.display(context.keyNames),
            right, textY, this.panelW * 0.5F, TEXT);
      }
      if (setting instanceof GuiSetting.Mode mode) {
         float left = this.panelX + 8;
         outline(renderer, left, y + 4, this.panelW - 20, 28, 4);
         String prefix = setting.label + " - ";
         Widgets.trimmed(renderer, prefix + mode.get(), left + 9, centerY(y + 4, 28, renderer.textHeight()),
            this.panelW - 48, TEXT);
         chevron(renderer, right - 17, y + 18);
         return Math.min(right - 20, left + 9 + renderer.textWidth(prefix));
      }
      if (setting instanceof GuiSetting.Number number) {
         drawNumberValue(renderer, number, number.display(), right - 64, y, 64);
         float valueX = sliderLeft(0) + this.sliderWidth() * UiLayout.clamp(number.progress(), 0, 1);
         renderer.roundedRect(sliderLeft(0), y + 38, sliderWidth(), 2, 0, LINE);
         renderer.roundedRect(sliderLeft(0), y + 38, valueX - sliderLeft(0), 2, 0, this.accent);
         triangle(renderer, valueX, y + 39, true);
         return right - 64;
      }
      if (setting instanceof GuiSetting.Range range) {
         drawNumberValue(renderer, range.lower, range.display(range.lower), right - 108, y, 46);
         drawNumberValue(renderer, range.upper, range.display(range.upper), right - 46, y, 46);
         renderer.scaledText("↔", right - 58, y + 13, 0.85F, 0xFF505050);
         float[] positions = rangePositions(range);
         renderer.roundedRect(sliderLeft(0), y + 38, sliderWidth(), 2, 0, LINE);
         renderer.roundedRect(positions[0], y + 38, positions[1] - positions[0], 2, 0, this.accent);
         triangle(renderer, positions[0], y + 39, true);
         triangle(renderer, positions[1], y + 39, false);
         return right - 108;
      }
      if (setting instanceof GuiSetting.Text input) {
         float left = this.panelX + 8;
         outline(renderer, left, y + 25, this.panelW - 20, 24, 3);
         String value = input == this.editing ? this.textBuffer + "|" : input.get();
         if (input == this.editing) while (value.length() > 1 && renderer.textWidth(value) > this.panelW - 38) value = value.substring(1);
         Widgets.trimmed(renderer, value, left + 8, centerY(y + 25, 24, renderer.textHeight()), this.panelW - 38, TEXT);
         return left;
      }
      if (setting instanceof GuiSetting.Color color) {
         renderer.roundedRect(right - 23, centerY(y, 30, 12), 23, 12, 3, color.get());
         return drawRight(renderer, color.hex(), right - 30, textY, this.panelW * 0.5F, TEXT);
      }
      float left = this.panelX + 8;
      outline(renderer, left, y + 3, this.panelW - 20, 24, 3);
      Widgets.trimmed(renderer, setting.label, left + 8, textY, this.panelW - 48, TEXT);
      chevron(renderer, right - 17, y + 15);
      return right - 24;
   }

   private void drawNumberValue(GuiRenderer renderer, GuiSetting.Number number, String display, float x, float y, float width) {
      this.numberBoxes.put(number, new float[]{x, y + 2, width, 25});
      String text = number == this.editingNumber ? this.textBuffer + "|" : display;
      while (number == this.editingNumber && text.length() > 1 && renderer.textWidth(text) * 0.85F > width) text = text.substring(1);
      text = renderer.trim(text, width / 0.85F);
      renderer.scaledText(text, x + width - renderer.textWidth(text) * 0.85F, y + 13, 0.85F, TEXT);
   }

   private float[] rangePositions(GuiSetting.Range range) {
      float lower = sliderLeft(0) + sliderWidth() * UiLayout.clamp(range.lower.progress(), 0, 1);
      float upper = sliderLeft(0) + sliderWidth() * UiLayout.clamp(range.upper.progress(), 0, 1);
      if (upper - lower < 18) {
         float middle = (lower + upper) / 2;
         lower = Math.max(sliderLeft(0), Math.min(sliderLeft(0) + sliderWidth() - 18, middle - 9));
         upper = lower + 18;
      }
      return new float[]{lower, upper};
   }

   private static void outline(GuiRenderer renderer, float x, float y, float width, float height, float radius) {
      renderer.roundedRect(x, y, width, height, radius, LINE);
      renderer.roundedRect(x + 1, y + 1, width - 2, height - 2, Math.max(0, radius - 1), 0xFF181818);
   }

   private void drawToggle(GuiRenderer renderer, float x, float y, boolean enabled) {
      renderer.roundedRect(x, y, 23, 12, 6, enabled ? this.accent : 0xFF343434);
      renderer.circle(x + (enabled ? 17 : 6), y + 6, 4, BODY);
   }

   private static void chevron(GuiRenderer renderer, float x, float y) {
      for (int i = 0; i < 4; i++) {
         renderer.roundedRect(x - 3 + i, y - 1 + i * 0.5F, 1, 1, 0, TEXT);
         renderer.roundedRect(x + 3 - i, y - 1 + i * 0.5F, 1, 1, 0, TEXT);
      }
   }

   private void drawScrollbar(GuiRenderer renderer, float x, float y, float height, float scroll, float maximum) {
      float thumb = Math.min(height, Math.max(12, height * height / (height + maximum)));
      renderer.roundedRect(x, y, 2, height, 0, LINE);
      renderer.roundedRect(x, y + (height - thumb) * scroll / maximum, 2, thumb, 0, this.accent);
   }

   private void triangle(GuiRenderer renderer, float point, float center, boolean right) {
      for (int row = 0; row < 16; row++) {
         float width = Math.max(1, 8 * (1 - Math.abs(row - 7.5F) / 8));
         renderer.roundedRect(right ? point - 8 : point + 8 - width, center - 8 + row, width, 1, 0, this.accent);
      }
   }

   private void drawHeaderMenu(GuiRenderer renderer, float mouseX, float mouseY) {
      this.headerMenuBoxes.clear();
      if (!this.headerMenu) return;
      float x = this.panelX + this.panelW - 114, y = this.panelY + 32;
      renderer.roundedRect(x, y, 110, 76, 3, LINE);
      renderer.roundedRect(x + 1, y + 1, 108, 74, 2, BODY);
      String[] labels = {this.module != null && this.module.isEnabled() ? "Disable module" : "Enable module", "Bind", "Back"};
      for (int i = 0; i < labels.length; i++) {
         float top = y + 2 + i * 24;
         float[] box = new float[]{x + 2, top, 106, 24};
         this.headerMenuBoxes.add(box);
         if (UiLayout.contains(mouseX, mouseY, box[0], top, box[2], box[3])) renderer.roundedRect(box[0], top, box[2], box[3], 0, DARK);
         renderer.text(labels[i], x + 9, centerY(top, 24, renderer.textHeight()), i == 1 && this.firstBind() == null ? 0xFF505050 : TEXT);
      }
   }

   private GuiSetting.Keybind firstBind() {
      for (GuiSetting setting : this.settings) if (setting instanceof GuiSetting.Keybind bind && bind.isVisible()) return bind;
      return null;
   }

   private GuiSetting.Number numberAt(float x, float y) {
      for (var entry : this.numberBoxes.entrySet()) {
         float[] box = entry.getValue();
         if (UiLayout.contains(x, y, box[0], box[1], box[2], box[3])) return entry.getKey();
      }
      return null;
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

   private float controlRight() { return this.contentX + this.contentW - 8; }

   private float sliderWidth() { return this.panelW - 24; }

   private float numberColumnWidth() { return Math.min(60, this.contentW * 0.20F); }

   private float numberValueWidth(GuiRenderer renderer, GuiSetting.Number number) {
      return this.numberColumnWidth();
   }

   private float sliderLeft(float valueWidth) {
      return this.panelX + 12;
   }

   private void drawAdvanced(GuiRenderer renderer, GuiRenderContext context,
                             float mouseX, float mouseY) {
      if (this.advancedCount() == 0) { return; }
      float y = this.advancedHeaderTop();
      if (y + 14.0F < this.bodyTop || y > this.bodyBottom) { return; }
      boolean hover = UiLayout.contains(mouseX, mouseY, this.contentX + 20, y,
         this.contentW - 40, 14.0F);
      String label = (this.advancedOpen ? "v Advanced (" : "> Advanced (") + this.advancedCount() + ")";
      renderer.pushClip(this.contentX, this.bodyTop, this.contentW, this.bodyBottom - this.bodyTop);
      renderer.text(label, this.contentX + 20, centerY(y, 14.0F, renderer.textHeight()),
         hover ? TEXT : TEXT);
      renderer.popClip();
   }

   private void drawModePopup(GuiRenderer renderer, GuiRenderContext context,
                              float mouseX, float mouseY) {
      if (this.openMode == null || this.modeBox == null) { return; }
      float width = 0.0F;
      for (String option : this.modeOptions) {
         width = Math.max(width, renderer.textWidth(option));
      }

      width = Math.min(this.contentW - 8.0F, Math.max(70.0F, width + 18.0F));
      int visibleRows = this.visibleModeRows();
      int maxOffset = this.modeOptions.size() - visibleRows;
      this.modeOffset = Math.min(this.modeOffset, maxOffset);
      float height = visibleRows * MODE_ROW_HEIGHT + 6.0F;
      float x = Math.max(this.contentX + 4.0F,
         Math.min(this.panelX + this.panelW - width - 4.0F, this.modeBox[0] + this.modeBox[2] - width));
      float y = this.modeBox[1] + this.modeBox[3] + 1.0F;
      if (y + height > this.panelY + this.panelH - 4.0F) {
         y = this.modeBox[1] - height - 1.0F;
      }
      y = Math.max(this.panelY + 4.0F, y);

      renderer.roundedRect(x, y, width, height, 3.0F, BODY);
      renderer.roundedRect(x, y, width, height, 3.0F, 0x33000000);
      this.modeOptionBoxes.clear();
      String selected = this.openMode.get();
      for (int index = 0; index < visibleRows; index++) {
         String option = this.modeOptions.get(this.modeOffset + index);
         float optionY = y + 3.0F + index * MODE_ROW_HEIGHT;
         boolean hover = UiLayout.contains(mouseX, mouseY, x, optionY, width, MODE_ROW_HEIGHT);
         if (hover) {
            renderer.roundedRect(x + 2.0F, optionY, width - 4.0F, MODE_ROW_HEIGHT, 2.0F, DARK);
         }
         if (option.equals(selected)) {
            renderer.roundedRect(x + 2.0F, optionY, 2.0F, MODE_ROW_HEIGHT, 1.0F, this.accent);
         }
         Widgets.trimmed(renderer, option, x + 8.0F, centerY(optionY, MODE_ROW_HEIGHT, renderer.textHeight()), width - 16.0F,
            option.equals(selected) ? this.accent : TEXT);
         this.modeOptionBoxes.add(new float[]{x, optionY, width, MODE_ROW_HEIGHT});
      }
      if (maxOffset > 0) {
         drawScrollbar(renderer, x + width - 4, y + 3,
            visibleRows * MODE_ROW_HEIGHT, this.modeOffset, maxOffset);
      }
   }

   private int visibleModeRows() {
      int rows = Math.max(1, (int)((this.panelH - 14.0F) / MODE_ROW_HEIGHT));
      return Math.min(this.modeOptions.size(), rows);
   }

   public boolean mouseClicked(float mouseX, float mouseY, int button) {
      return mouseClicked(mouseX, mouseY, button, false);
   }

   private boolean overModuleName(float mouseX, float mouseY) {
      return UiLayout.contains(mouseX, mouseY, this.panelX + 4, this.panelY + 3, this.panelW - 64, 29);
   }

   @Override public boolean mouseClicked(float mouseX, float mouseY, int button, boolean doubleClick) {
      this.layout();
      if (this.headerMenu) {
         for (int index = 0; index < this.headerMenuBoxes.size(); index++) {
            float[] box = this.headerMenuBoxes.get(index);
            if (!UiLayout.contains(mouseX, mouseY, box[0], box[1], box[2], box[3])) continue;
            if (button == 1) { this.host.copyText(index == 0 ? "Enabled" : index == 1 ? "Bind" : "Back"); return true; }
            if (button != 0) return true;
            this.headerMenu = false;
            if (index == 0 && this.module != null && this.module.canToggle()) { this.module.toggle(); this.host.save(); }
            if (index == 1) this.capturing = this.firstBind();
            if (index == 2) this.host.back();
            return true;
         }
         this.headerMenu = false;
         return true;
      }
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
               GuiSetting.Number number = this.numberAt(mouseX, mouseY);
               if (number != null) { this.host.copyText(number == this.editingNumber ? this.textBuffer : number.display()); return true; }
               float valueLeft = this.controlLefts.getOrDefault(setting, this.controlRight());
               boolean label = setting instanceof GuiSetting.Text ? mouseY < box[1] + 25 : mouseX < valueLeft;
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

      if (UiLayout.contains(mouseX, mouseY, this.panelX + this.panelW - 31, this.panelY + 3, 27, 30)) {
         this.headerMenu = true;
         return true;
      }
      if (UiLayout.contains(mouseX, mouseY, this.panelX + this.panelW - 56, this.panelY + 5, 20, 20)) {
         this.capturing = this.firstBind();
         if (this.capturing == null) this.headerMenu = true;
         return true;
      }

      if (this.module != null && this.module.canToggle() && this.overModuleName(mouseX, mouseY)) {
         this.module.toggle();
         this.host.save();
         return true;
      }
      if (mouseY < this.bodyTop || mouseY > this.bodyBottom) { return true; }
      if (this.advancedCount() > 0 && UiLayout.contains(mouseX, mouseY, this.contentX + 20,
         this.advancedHeaderTop(), this.contentW - 40, 14.0F)) {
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
         } else if (setting instanceof GuiSetting.Number || setting instanceof GuiSetting.Range) {
            GuiSetting.Number number = this.numberAt(mouseX, mouseY);
            if (doubleClick && number != null) {
               this.editingNumber = number;
               this.textBuffer = number.integer ? Long.toString((long)number.get()) : Double.toString(number.get());
               this.replaceNumberOnType = true;
               this.textSelected = false;
            } else if (mouseY >= box[1] + 26 && mouseX >= this.sliderLeft(0) - 8 && mouseX <= this.sliderLeft(0) + this.sliderWidth() + 8) {
               this.draggingRange = setting instanceof GuiSetting.Range range ? range : null;
               if (this.draggingRange != null) {
                  float[] positions = this.rangePositions(this.draggingRange);
                  this.dragging = Math.abs(mouseX - positions[0]) < Math.abs(mouseX - positions[1])
                     ? this.draggingRange.lower : this.draggingRange.upper;
               } else this.dragging = (GuiSetting.Number)setting;
               this.updateSlider(this.dragging, mouseX);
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
            this.textSelected = false;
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
      float progress = UiLayout.clamp((mouseX - barX) / this.sliderWidth(), 0, 1);
      if (this.draggingRange == null) number.setProgress(progress);
      else {
         double value = number.min + (number.max - number.min) * progress;
         number.set(number == this.draggingRange.lower ? Math.min(value, this.draggingRange.upper.get())
            : Math.max(value, this.draggingRange.lower.get()));
      }
   }

   private String copyValue(GuiSetting setting) {
      if (setting instanceof GuiSetting.Text text) return text == this.editing ? this.textBuffer : text.get();
      if (setting instanceof GuiSetting.Number number) return number == this.editingNumber ? this.textBuffer : number.display();
      if (setting instanceof GuiSetting.Range range) return range.display(range.lower) + " - " + range.display(range.upper);
      if (setting instanceof GuiSetting.Mode mode) return mode.get();
      if (setting instanceof GuiSetting.Keybind keybind) return keybind.display(this.host.keyNames());
      if (setting instanceof GuiSetting.Color color) return color.hex();
      if (setting instanceof GuiSetting.Toggle toggle) return toggle.get() ? "On" : "Off";
      return setting.label;
   }

   private boolean overNumberValue(GuiSetting.Number number, float mouseX, float mouseY) {
      if (mouseY < this.bodyTop || mouseY > this.bodyBottom) { return false; }
      return this.numberAt(mouseX, mouseY) == number;
   }

   public void mouseDragged(float mouseX, float mouseY, int button) {
      if (this.dragging != null) { this.updateSlider(this.dragging, mouseX); }
   }

   public void mouseReleased(float mouseX, float mouseY, int button) {
      if (this.dragging != null) {
         this.dragging = null;
         this.draggingRange = null;
         this.host.save();
      }
   }

   public boolean keyPressed(char typedChar, int keyCode) {
      return keyPressed(typedChar, keyCode, keyCode);
   }

   @Override public boolean keyPressed(char typedChar, int keyCode, int bindingKey) {
      if (this.headerMenu && keyCode == 1) { this.headerMenu = false; return true; }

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
            if (this.textSelected || this.editingNumber != null && this.replaceNumberOnType) {
               this.textBuffer = "";
               this.replaceNumberOnType = false;
               this.textSelected = false;
            } else if (!this.textBuffer.isEmpty()) {
               this.textBuffer = this.textBuffer.substring(0, this.textBuffer.offsetByCodePoints(this.textBuffer.length(), -1));
            }
         } else if (keyCode == 28 || keyCode == 156) {
            this.commitText();
         } else if (this.editingNumber != null) {
            if ((typedChar >= '0' && typedChar <= '9') || typedChar == '-'
               || (typedChar == '.' && !this.editingNumber.integer)) {
               if (this.replaceNumberOnType || this.textSelected) { this.textBuffer = ""; }
               this.replaceNumberOnType = false;
               this.textSelected = false;
               if (this.textBuffer.length() < 24) { this.textBuffer += typedChar; }
            }
         } else if (typedChar >= ' ' && this.editing.accepts(typedChar)
            && (this.textSelected || this.textBuffer.length() < this.editing.maxLength)) {
            if (this.textSelected) { this.textBuffer = ""; this.textSelected = false; }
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

   @Override public boolean textCommand(TextCommand command, String clipboard) {
      if (this.capturing != null || this.editing == null && this.editingNumber == null) { return false; }
      switch (command) {
         case SELECT_ALL -> this.textSelected = true;
         case COPY -> this.host.copyText(this.textBuffer);
         case CUT -> {
            this.host.copyText(this.textBuffer);
            this.textBuffer = "";
            this.textSelected = false;
            this.replaceNumberOnType = false;
         }
         case PASTE -> {
            if (this.editingNumber != null) {
               String pasted = clipboard == null ? "" : clipboard.strip();
               String suffix = this.editingNumber.suffix.strip();
               if (!suffix.isEmpty() && pasted.endsWith(suffix)) pasted = pasted.substring(0, pasted.length() - suffix.length()).strip();
               String candidate = this.textSelected || this.replaceNumberOnType ? pasted : this.textBuffer + pasted;
               try {
                  double value = Double.parseDouble(candidate);
                  if (!Double.isFinite(value) || candidate.length() > 24 || this.editingNumber.integer && value != Math.rint(value)) return true;
                  this.textBuffer = candidate;
               } catch (NumberFormatException ignored) { return true; }
            } else {
               if (this.editing.numericOnly && clipboard != null && clipboard.strip().chars().anyMatch(value -> !this.editing.accepts((char) value))) return true;
               int used = this.textSelected ? 0 : this.textBuffer.length();
               String pasted = ClipboardText.clean(clipboard, this.editing.maxLength - used, this.editing::accepts);
               if (pasted.isEmpty()) return true;
               this.textBuffer = (this.textSelected ? "" : this.textBuffer) + pasted;
            }
            this.textSelected = false;
            this.replaceNumberOnType = false;
         }
      }
      return true;
   }

   private void commitText() {
      this.textSelected = false;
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
   public float contentLeft() { return this.contentX; }
   public float contentWidth() { return this.contentW; }

}
