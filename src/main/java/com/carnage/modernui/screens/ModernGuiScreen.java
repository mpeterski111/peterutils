package com.carnage.modernui.screens;

import com.carnage.modernui.core.GuiFilter;
import com.carnage.modernui.core.GuiHost;
import com.carnage.modernui.core.GuiModule;
import com.carnage.modernui.core.GuiRenderContext;
import com.carnage.modernui.core.GuiRenderer;
import com.carnage.modernui.core.HoverFade;
import com.carnage.modernui.core.PortableScreen;
import com.carnage.modernui.core.UiLayout;
import com.carnage.modernui.core.Widgets;
import com.carnage.modernui.core.ClipboardText;
import com.carnage.modernui.core.TextCommand;
import com.carnage.modernui.themes.Theme;
import java.util.ArrayList;
import java.util.List;

/**
 * Portable Modern GUI module browser.
 *
 * <p>Geometry, spacing, colours, wrapped category chips, search behaviour,
 * clipping and hit testing mirror the Carnage Modern GUI. The only data source
 * is the target client's {@link com.carnage.modernui.core.ClientGuiAdapter}.</p>
 */
public final class ModernGuiScreen extends PortableScreen {
   private static final float ROW_HEIGHT = 30.0F;
   private static final float ROW_GAP = 4.0F;
   private static final float HEADER_HEIGHT = 20.0F;
   private static final float CHIP_HEIGHT = 13.0F;

   private final List<GuiModule> modules = new ArrayList<GuiModule>();
   private final List<GuiModule> visible = new ArrayList<GuiModule>();
   private final List<float[]> rowBoxes = new ArrayList<float[]>();
   private final List<GuiModule> rowModules = new ArrayList<GuiModule>();
   private final List<float[]> categoryBoxes = new ArrayList<float[]>();
   private final List<String> categoryNames = new ArrayList<String>();
   private final HoverFade hovers = new HoverFade();

   private String query = "";
   private boolean searchFocused;
   private String selectedCategory = GuiFilter.CATEGORY_ALL;
   private float scroll;
   private float maxScroll;
   private float panelX;
   private float panelY;
   private float panelW;
   private float panelH;
   private float listTop;
   private float listBottom;
   private float searchX;
   private float searchW;
   private float themeX;
   private float clientX;
   private boolean compactHeader;

   public ModernGuiScreen(GuiHost host) {
      super(host);
   }

   public void init() {
      this.modules.clear();
      this.modules.addAll(this.host.adapter().modules());
      this.selectedCategory = GuiFilter.sanitizeCategory(
         this.host.adapter().preferences().get("category", GuiFilter.CATEGORY_ALL),
         this.host.adapter().categories());
      this.scroll = 0.0F;
      this.hovers.clear();
      this.layout();
   }

   private void layout() {
      float vw = this.host.viewport().virtualWidth;
      float vh = this.host.viewport().virtualHeight;
      float[] panel = UiLayout.panel(vw, vh);
      this.panelW = panel[0];
      this.panelH = panel[1];
      this.panelX = (vw - this.panelW) / 2.0F;
      this.panelY = (vh - this.panelH) / 2.0F;
      this.compactHeader = this.panelW < 430.0F;
      this.searchW = Math.min(this.compactHeader ? 96.0F : 150.0F, this.panelW * 0.32F);
      this.searchX = this.panelX + this.panelW - this.searchW - 34.0F;
      this.themeX = this.searchX - 86.0F;
      this.clientX = this.searchX - 44.0F;
      this.rebuildVisible();
      this.layoutCategories();
      float viewport = Math.max(1.0F, this.listBottom - this.listTop);
      this.maxScroll = UiLayout.maxScroll(this.visible.size(), ROW_HEIGHT, ROW_GAP, viewport);
      this.scroll = GuiFilter.clampScroll(this.scroll, this.maxScroll);
      this.layoutRows();
   }

   private void rebuildVisible() {
      this.visible.clear();
      for (GuiModule module : this.modules) {
         if (!GuiFilter.CATEGORY_ALL.equals(this.selectedCategory)
            && !this.selectedCategory.equalsIgnoreCase(module.category)) {
            continue;
         }

         if (!GuiFilter.matchesModule(module, this.query)) {
            continue;
         }

         this.visible.add(module);
      }
   }

   /** Wrapped category chips; the last chip is always All. */
   private void layoutCategories() {
      this.categoryBoxes.clear();
      this.categoryNames.clear();
      float maxRight = this.panelX + this.panelW - 8.0F;
      float x = this.panelX + 8.0F;
      float y = this.panelY + HEADER_HEIGHT + 5.0F;
      List<String> categories = GuiFilter.categoriesWithAll(this.host.adapter().categories());
      for (String category : categories) {
         if (!GuiFilter.CATEGORY_ALL.equals(category) && this.countIn(category) == 0) {
            continue;
         }

         float width = this.host.renderer().textWidth(category) + 12.0F;
         if (x + width > maxRight && x > this.panelX + 8.0F) {
            x = this.panelX + 8.0F;
            y += CHIP_HEIGHT + 4.0F;
         }

         this.categoryBoxes.add(new float[]{x, y, width, CHIP_HEIGHT});
         this.categoryNames.add(category);
         x += width + 4.0F;
      }

      this.listTop = y + CHIP_HEIGHT + 4.0F;
      this.listBottom = Math.max(this.listTop + 20.0F, this.panelY + this.panelH - 16.0F);
   }

   private int countIn(String category) {
      int count = 0;
      for (GuiModule module : this.modules) {
         if (category.equalsIgnoreCase(module.category)) {
            count++;
         }
      }

      return count;
   }

   /** Hitboxes are rebuilt with the same geometry the renderer uses. */
   private void layoutRows() {
      this.rowBoxes.clear();
      this.rowModules.clear();
      float y = this.listTop - this.scroll;
      for (GuiModule module : this.visible) {
         if (y + ROW_HEIGHT > this.listTop - 1.0F && y < this.listBottom + 1.0F) {
            this.rowBoxes.add(new float[]{this.panelX + 8.0F, y, this.panelW - 16.0F, ROW_HEIGHT});
            this.rowModules.add(module);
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
      this.drawLogo(renderer, context);

      float titleX = this.panelX + 30.0F;
      if (this.panelW >= 300.0F) {
         String title = this.compactHeader ? context.branding.shortTitle : context.branding.title;
         float titleMax = Math.max(0.0F, this.themeX - titleX - 8.0F);
         renderer.text(renderer.trim(title, titleMax), titleX, this.panelY + 6.0F, theme.text);
         if (!this.compactHeader && !context.branding.version.isEmpty()) {
            String version = "v" + context.branding.version;
            float versionX = titleX + renderer.textWidth(renderer.trim(title, titleMax)) + 6.0F;
            if (versionX + renderer.textWidth(version) <= this.themeX - 8.0F) {
               renderer.text(version, versionX, this.panelY + 7.0F, theme.dim);
            }
         }
      }

      renderer.roundedRect(this.themeX, this.panelY + 3.0F, 38.0F, 14.0F, 3.0F, theme.accentSoft);
      renderer.text("Theme", this.themeX + 5.0F, this.panelY + 6.0F, theme.text);
      renderer.roundedRect(this.clientX, this.panelY + 3.0F, 40.0F, 14.0F, 3.0F, theme.header);
      renderer.text("Client", this.clientX + 5.0F, this.panelY + 6.0F, theme.accent);
      renderer.roundedRect(this.searchX, this.panelY + 3.0F, this.searchW, 14.0F, 3.0F, theme.header);
      String search = this.query.isEmpty() ? (this.searchFocused ? "|" : "Search")
         : this.query + (this.searchFocused ? "|" : "");
      renderer.text(renderer.trim(search, this.searchW - 8.0F), this.searchX + 5.0F,
         this.panelY + 6.0F, this.query.isEmpty() ? theme.dim : theme.text);

      renderer.roundedRect(this.panelX + this.panelW - 26.0F, this.panelY + 3.0F, 18.0F, 14.0F,
         3.0F, theme.rowHover);
      renderer.text("x", this.panelX + this.panelW - 20.0F, this.panelY + 7.0F, theme.text);

      this.drawCategories(renderer, context, mouseX, mouseY);
      this.drawRows(renderer, context, mouseX, mouseY);

      renderer.endFrame();
   }

   private void drawLogo(GuiRenderer renderer, GuiRenderContext context) {
      float x = this.panelX + 8.0F;
      float y = this.panelY + 2.0F;
      if (context.branding.logoTextureKey != null && !context.branding.logoTextureKey.isEmpty()) {
         renderer.texture(context.branding.logoTextureKey, x, y, 16.0F, 16.0F, 0xFFFFFFFF);
      } else {
         renderer.roundedRect(x, y, 16.0F, 16.0F, 3.0F, context.theme.accentSoft);
         Widgets.badge(renderer, x, y, 16.0F, context.branding.logoGlyph, context.theme.text);
      }
   }

   private void drawCategories(GuiRenderer renderer, GuiRenderContext context,
                               float mouseX, float mouseY) {
      for (int index = 0; index < this.categoryBoxes.size(); index++) {
         float[] box = this.categoryBoxes.get(index);
         String category = this.categoryNames.get(index);
         boolean selected = category.equals(this.selectedCategory);
         boolean hover = UiLayout.contains(mouseX, mouseY, box[0], box[1], box[2], box[3]);
         float fade = this.hovers.update("category:" + category, hover && !selected,
            context.deltaSeconds);
         int fill = selected ? context.theme.accent
            : com.carnage.modernui.core.ColorUtil.mix(context.theme.row, context.theme.rowHover, fade);
         renderer.roundedRect(box[0], box[1], box[2], box[3], 6.5F, fill);
         renderer.text(category, box[0] + 6.0F, box[1] + 3.0F, selected ? 0xFFFFFFFF : context.theme.dim);
      }
   }

   private void drawRows(GuiRenderer renderer, GuiRenderContext context,
                         float mouseX, float mouseY) {
      if (this.visible.isEmpty()) {
         renderer.text("No modules match", this.panelX + 12.0F, this.listTop + 8.0F, context.theme.dim);
         return;
      }

      renderer.pushClip(this.panelX, this.listTop, this.panelW, this.listBottom - this.listTop);
      for (int index = 0; index < this.rowBoxes.size(); index++) {
         float[] box = this.rowBoxes.get(index);
         GuiModule module = this.rowModules.get(index);
         boolean hover = UiLayout.contains(mouseX, mouseY, box[0], Math.max(box[1], this.listTop),
            box[2], Math.min(box[1] + box[3], this.listBottom) - Math.max(box[1], this.listTop));
         boolean enabled = module.isEnabled();
         float fade = this.hovers.update("row:" + module.id, hover && !enabled, context.deltaSeconds);
         int base = enabled ? context.theme.rowActive
            : com.carnage.modernui.core.ColorUtil.mix(context.theme.row, context.theme.rowHover, fade);
         renderer.roundedRect(box[0], box[1], box[2], box[3], 4.0F, base);
         if (enabled) {
            renderer.roundedRect(box[0], box[1], 2.0F, box[3], 1.0F, context.theme.accent);
         }

         Widgets.icon(renderer, this.host.adapter().iconProvider(), module,
            this.panelX + 14.0F, box[1] + 7.0F, 16.0F, module.accent());
         Widgets.trimmed(renderer, module.name, this.panelX + 36.0F, box[1] + 5.0F,
            this.panelW - 88.0F, this.host.adapter().moduleNameColor(module, context.theme));
         Widgets.trimmed(renderer, module.description, this.panelX + 36.0F, box[1] + 16.0F,
            this.panelW - 88.0F, context.theme.dim);
         if (module.canToggle()) {
            Widgets.toggle(renderer, this.panelX + this.panelW - 46.0F, box[1] + 9.5F, 18.0F, 9.0F,
               enabled, context.theme.accent, 0xFF3A3A46);
         }
         if (module.hasSettings() || !module.canToggle()) {
            renderer.text("...", this.panelX + this.panelW - 22.0F, box[1] + 12.0F, context.theme.dim);
         }
      }

      renderer.popClip();
      if (this.maxScroll > 0.0F) {
         float trackX = this.panelX + this.panelW - 5.0F;
         float trackH = this.listBottom - this.listTop;
         float viewport = Math.max(1.0F, trackH);
         float thumbH = Math.max(18.0F, trackH * (viewport / (viewport + this.maxScroll)));
         float thumbY = this.listTop + (trackH - thumbH) * (this.scroll / this.maxScroll);
         renderer.roundedRect(trackX, this.listTop, 2.0F, trackH, 1.0F, context.theme.header);
         renderer.roundedRect(trackX, thumbY, 2.0F, thumbH, 1.0F, context.theme.accent);
      }
   }

   public boolean mouseClicked(float mouseX, float mouseY, int button) {
      if (button != 0 && button != 1) { return false; }
      this.layout();
      if (button == 1) {
         boolean moduleRow = false;
         if (mouseY >= this.listTop && mouseY <= this.listBottom) {
            for (float[] box : this.rowBoxes)
               moduleRow |= UiLayout.contains(mouseX, mouseY, box[0], box[1], box[2], box[3]);
         }
         if (!moduleRow) return this.host.copyTextAt(mouseX, mouseY);
      }
      if (UiLayout.contains(mouseX, mouseY, this.themeX, this.panelY + 3.0F, 38.0F, 14.0F)) {
         this.host.openThemes();
         return true;
      }

      if (UiLayout.contains(mouseX, mouseY, this.clientX, this.panelY + 3.0F, 40.0F, 14.0F)) {
         this.host.openClientInfo();
         return true;
      }

      if (UiLayout.contains(mouseX, mouseY, this.searchX, this.panelY + 3.0F, this.searchW, 14.0F)) {
         this.searchFocused = true;
         return true;
      }

      if (UiLayout.contains(mouseX, mouseY, this.panelX + this.panelW - 26.0F,
         this.panelY + 3.0F, 18.0F, 14.0F)) {
         this.host.close();
         return true;
      }

      this.searchFocused = false;
      for (int index = 0; index < this.categoryBoxes.size(); index++) {
         float[] box = this.categoryBoxes.get(index);
         if (UiLayout.contains(mouseX, mouseY, box[0], box[1], box[2], box[3])) {
            this.selectedCategory = this.categoryNames.get(index);
            this.host.adapter().preferences().put("category", this.selectedCategory);
            this.host.save();
            this.scroll = 0.0F;
            this.layout();
            return true;
         }
      }

      if (mouseY < this.listTop || mouseY > this.listBottom) {
         return false;
      }

      for (int index = 0; index < this.rowBoxes.size(); index++) {
         float[] box = this.rowBoxes.get(index);
         if (!UiLayout.contains(mouseX, mouseY, box[0], box[1], box[2], box[3])) {
            continue;
         }

         GuiModule module = this.rowModules.get(index);
         boolean chevron = mouseX >= this.panelX + this.panelW - 26.0F;
         if (button == 1 || chevron || !module.canToggle()) {
            if (module.hasSettings() || !module.canToggle()) { this.host.openSettings(module); }
         } else if (button == 0) {
            module.toggle();
            this.host.save();
         }

         return true;
      }

      return true;
   }

   private boolean searchSelected;

   @Override public boolean textCommand(TextCommand command, String clipboard) {
      if (!this.searchFocused) return false;
      switch (command) {
         case SELECT_ALL -> this.searchSelected = true;
         case COPY -> this.host.copyText(this.query);
         case CUT -> { this.host.copyText(this.query); this.query = ""; this.searchSelected = false; }
         case PASTE -> {
            this.query = (this.searchSelected ? "" : this.query)
               + ClipboardText.clean(clipboard, 24 - (this.searchSelected ? 0 : this.query.length()), value -> true);
            this.searchSelected = false;
         }
      }
      this.scroll = 0;
      this.layout();
      return true;
   }

   public boolean keyPressed(char typedChar, int keyCode) {
      if (keyCode == 1) {
         if (this.searchFocused) {
            this.searchFocused = false;
         } else {
            this.host.close();
         }

         return true;
      }

      if (!this.searchFocused) {
         return false;
      }

      if (keyCode == 14) {
         if (this.searchSelected) {
            this.query = "";
            this.searchSelected = false;
         } else if (!this.query.isEmpty()) {
            this.query = this.query.substring(0, this.query.offsetByCodePoints(this.query.length(), -1));
         }
      } else if (keyCode == 28 || keyCode == 156) {
         this.searchFocused = false;
      } else if (typedChar >= ' ' && (this.searchSelected || this.query.length() < 24)) {
         if (this.searchSelected) { this.query = ""; this.searchSelected = false; }
         this.query = this.query + typedChar;
      }

      this.scroll = 0.0F;
      this.layout();
      return true;
   }

   public void mouseScrolled(float delta) {
      if (this.maxScroll > 0.0F) {
         this.scroll = Math.max(0.0F, Math.min(this.maxScroll, this.scroll - delta / 12.0F));
         this.layout();
      }
   }

   public float panelX() { return this.panelX; }
   public float panelY() { return this.panelY; }
   public float panelWidth() { return this.panelW; }
   public float panelHeight() { return this.panelH; }
   public float listTop() { return this.listTop; }
   public float listBottom() { return this.listBottom; }
   public float searchX() { return this.searchX; }
   public float searchWidth() { return this.searchW; }
   public float themeX() { return this.themeX; }
   public float clientX() { return this.clientX; }
   public String selectedCategory() { return this.selectedCategory; }
   public String query() { return this.query; }
   public List<float[]> categoryHitboxes() { return this.categoryBoxes; }
   public List<float[]> rowHitboxes() { return this.rowBoxes; }
   public List<GuiModule> rowModules() { return this.rowModules; }
   public List<GuiModule> visibleModules() { return this.visible; }
}
