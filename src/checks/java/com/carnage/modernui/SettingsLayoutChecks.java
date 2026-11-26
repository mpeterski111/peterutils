package com.carnage.modernui;

import com.carnage.modernui.core.*;
import com.carnage.modernui.input.KeyNames;
import com.carnage.modernui.input.Keybinds;
import com.carnage.modernui.screens.SettingsScreen;
import com.carnage.modernui.themes.*;
import java.util.*;

public final class SettingsLayoutChecks {
    public static void main(String[] args) throws Exception {
        for (int width : new int[]{320, 640, 960}) {
            for (int fontHeight : new int[]{9, 12}) checkLayout(width, fontHeight);
        }
        checkScrolling();
        checkCompactNavigation();
        CopyableText hits = new CopyableText();
        hits.pushClip(10, 10, 30, 20);
        hits.add("clipped", 0, 0, 100, 100);
        check(hits.at(5, 15) == null, "clipped text must not be copied outside the viewport");
        check("clipped".equals(hits.at(15, 15)), "visible clipped text is copyable");
        hits.popClip();
        hits.clear();
        check(hits.at(15, 15) == null, "previous frame text must not survive");
        for (int scale : new int[]{1, 2, 3, 4}) {
            GuiViewport viewport = GuiViewport.fromScaled(1920 / scale, 1080 / scale, scale, 1920, 1080);
            check(Math.abs(viewport.virtualWidth - 960) < 1, "GUI scales must preserve design geometry");
        }
        System.out.println("Settings layout and clipboard checks passed.");
        if (args.length == 2) SettingsPreview.write(args[0], args[1]);
    }

    private static void checkLayout(int width, int fontHeight) {
        Host host = new Host(width, 600, new Renderer(fontHeight));
        double[] number = {40}; boolean[] enabled = {false}; int[] key = {-1}; int[] actions = {0};
        String longText = "minecraft:block.note_block.pling";
        GuiModule module = new GuiModule("test", "Module settings", "Shared controls", "General", false, () -> true, value -> {});
        module.add(new GuiSetting.Number("delay", "Delay", 0, 250, true, " ms", () -> number[0], value -> number[0] = value));
        module.add(new GuiSetting.Text("sound", "Sound ID", false, 128, () -> longText, value -> {}));
        module.add(new GuiSetting.Toggle("toggle", "Custom sound", () -> enabled[0], value -> enabled[0] = value));
        module.add(new GuiSetting.Mode("mode", "Style", List.of("Compact", "Detailed"), () -> "Compact", value -> actions[0]++));
        module.add(new GuiSetting.Keybind("bind", "Bind", () -> key[0], value -> key[0] = value));
        module.add(new GuiSetting.Color("color", "Color", () -> 0xFFFFD166, value -> actions[0]++));
        module.add(new GuiSetting.Action("action", "Preview", () -> actions[0]++));
        SettingsScreen screen = new SettingsScreen(host, module);
        screen.init(); host.draw(screen);
        List<float[]> boxes = screen.rowHitboxes();
        check(boxes.size() == 7, "all control types fit in this fixture");
        for (int i = 0; i < boxes.size(); i++) {
            float[] box = boxes.get(i);
            Renderer.Text label = host.renderer.find(module.settings.get(i).label);
            float expectedY = i == 1 ? box[1] + 6 : box[1] + (box[3] - fontHeight) / 2;
            check(Math.abs(label.y() - expectedY) < 0.01, "labels align to their control band using font height");
            if (i > 0) check(box[1] - boxes.get(i - 1)[1] >= boxes.get(i - 1)[3] + 8, "form rows never overlap");
            check(box[0] >= screen.contentLeft() + 20, "form stays in the right column");
            screen.mouseClicked(box[0] + 13, box[1] + 13, 1);
            check(host.copied.equals(module.settings.get(i).label), "right-click label copies label");
        }
        float right = screen.panelX() + screen.panelWidth() - 22;
        screen.mouseClicked(right, boxes.get(1)[1] + 36, 1);
        check(longText.equals(host.copied), "copy full untruncated sound ID");
        screen.mouseClicked(right, boxes.get(0)[1] + 13, 1);
        check("40 ms".equals(host.copied) && number[0] == 40, "copying a number cannot drag it");
        screen.mouseClicked(right, boxes.get(2)[1] + 13, 1);
        check(!enabled[0] && "Off".equals(host.copied), "copying a toggle cannot change it");
        screen.mouseClicked(right, boxes.get(5)[1] + 13, 1);
        check("#FFD166".equals(host.copied) && actions[0] == 0, "copying a color cannot open its picker");
        screen.mouseClicked(right, boxes.get(6)[1] + 13, 1);
        check(actions[0] == 0, "copying a button cannot execute it");
        screen.mouseClicked(right, boxes.get(0)[1] + 13, 0, true);
        screen.keyPressed('8', 0); screen.keyPressed('5', 0); screen.keyPressed('\0', 28);
        check(number[0] == 85, "double-click numerical editing remains functional");
        screen.mouseClicked(right, boxes.get(4)[1] + 13, 0);
        screen.mouseClicked(right, boxes.get(4)[1] + 13, 1);
        check(key[0] == Keybinds.mouse(1), "right mouse binding remains available while capturing");
        screen.mouseClicked(right, boxes.get(2)[1] + 13, 0);
        check(enabled[0], "left-click toggle still works");
        check(host.renderer.trim("abcdef", 0).isEmpty(), "zero-width text cannot overflow");
        check(host.renderer.textWidth(host.renderer.trim("abcdef", 5)) <= 5, "narrow ellipsis stays within bounds");
        Renderer.Text label = host.renderer.find("Delay");
        Renderer.Text value = host.renderer.find("40 ms");
        check(label.y() == value.y(), "slider value and label share a vertical center");
        float sliderStart = screen.contentLeft() + screen.contentWidth() * 0.44F;
        float sliderEnd = screen.contentLeft() + screen.contentWidth() - 20 - Math.min(68, screen.contentWidth() * 0.25F) - 12;
        screen.mouseClicked(sliderStart + 2, boxes.get(0)[1] + 25, 0);
        screen.mouseDragged(sliderEnd, boxes.get(0)[1] + 25, 0);
        screen.mouseReleased(right, boxes.get(0)[1] + 25, 0);
        check(number[0] == 250, "inline slider drag reaches its maximum");
        float originalY = screen.panelY();
        screen.mouseClicked(right, screen.panelY() + 80, 0);
        for (char ch : "sound".toCharArray()) screen.keyPressed(ch, 0);
        host.draw(screen);
        check(screen.visibleRows().size() == 2, "search finds labels across configuration controls");
        check(screen.panelY() == originalY, "search does not move the window");
        for (int i = 0; i < 5; i++) screen.keyPressed('\0', 14);
        screen.keyPressed('\0', 1);
        check(screen.visibleRows().size() == 7, "clearing search restores all controls");
        for (String group : List.of("Keybinds", "Appearance", "Actions", "Preferences", "All settings")) {
            int navIndex = screen.navigationGroups().indexOf(group);
            float[] nav = screen.navigationHitboxes().get(navIndex);
            String before = screen.selectedGroup();
            screen.mouseClicked(nav[0] + 8, nav[1] + nav[3] / 2, 1);
            check(screen.selectedGroup().equals(before), "right-clicking navigation cannot change sections");
            screen.mouseClicked(nav[0] + 8, nav[1] + nav[3] / 2, 0);
            host.draw(screen);
            check(screen.selectedGroup().equals(group), "navigation opens the chosen section");
            int expected = group.equals("All settings") ? 7 : group.equals("Preferences") ? 4 : 1;
            check(screen.visibleRows().size() == expected, "section filters the correct setting types");
            check(screen.panelY() == originalY, "section navigation keeps the workspace stationary");
            check(actions[0] == 0, "navigation cannot activate action buttons or color pickers");
        }
    }

    static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }

    private static void checkCompactNavigation() {
        Host host = new Host(640, 240, new Renderer(12));
        GuiModule module = new GuiModule("small", "Compact module", "", "General", false, () -> true, value -> {});
        module.add(new GuiSetting.Toggle("toggle", "Toggle", () -> false, value -> {}));
        module.add(new GuiSetting.Color("color", "Color", () -> 0xFFFFFFFF, value -> {}));
        module.add(new GuiSetting.Keybind("bind", "Bind", () -> -1, value -> {}));
        module.add(new GuiSetting.Action("run", "Run", () -> {}));
        SettingsScreen screen = new SettingsScreen(host, module);
        screen.init(); host.draw(screen);
        check(screen.navigationHitboxes().size() == 5, "all sections remain available on a short window");
        for (float[] nav : screen.navigationHitboxes()) {
            check(nav[1] >= screen.panelY() + 84, "compact navigation clears the module icon");
            check(nav[1] + nav[3] <= screen.panelY() + screen.panelHeight() - 44, "navigation clears the module switch");
        }
    }

    private static void checkScrolling() {
        Host host = new Host(320, 240, new Renderer(9));
        GuiModule module = new GuiModule("long", "Long settings", "", "General", false, () -> true, value -> {});
        for (int i = 0; i < 40; i++) {
            int value = i;
            module.add(new GuiSetting.Number("value" + i, "Value " + i, 0, 100, true, " ms", () -> value, ignored -> {}));
        }
        SettingsScreen screen = new SettingsScreen(host, module);
        screen.init(); host.draw(screen);
        check(screen.rowHitboxes().size() < 40, "long pages clip off-screen cards");
        screen.mouseScrolled(-120000);
        host.draw(screen);
        float[] last = screen.rowHitboxes().getLast();
        check(last[1] + last[3] <= screen.bodyBottom(), "last card is reachable at the bottom");
        screen.mouseClicked(screen.panelX() + screen.panelWidth() - 22, last[1] + 25, 1);
        check("39 ms".equals(host.copied), "copying uses the scrolled row");
    }

    static class Renderer implements GuiRenderer {
        record Text(String value, float x, float y) { }
        final int fontHeight;
        final List<Text> texts = new ArrayList<>();
        Renderer(int fontHeight) { this.fontHeight = fontHeight; }
        Text find(String value) { return texts.stream().filter(t -> t.value.equals(value)).reduce((first, second) -> second).orElseThrow(); }
        public void background(Theme theme) { texts.clear(); }
        public void beginFrame(GuiViewport viewport) { }
        public void endFrame() { }
        public void roundedRect(float x, float y, float w, float h, float r, int color) { }
        public void circle(float x, float y, float r, int color) { }
        public void text(String text, float x, float y, int color) { texts.add(new Text(text, x, y)); }
        public int textWidth(String text) { return text.length() * 6; }
        public float textHeight() { return fontHeight; }
        public void pushClip(float x, float y, float w, float h) { }
        public void popClip() { }
    }

    static final class Host implements GuiHost {
        final GuiViewport viewport;
        final Renderer renderer;
        String copied = "";
        Host(int w, int h, Renderer renderer) { this.viewport = GuiViewport.of(w, h); this.renderer = renderer; }
        void draw(SettingsScreen screen) {
            screen.render(new GuiRenderContext(renderer, viewport, theme(), Branding.of("PeterUtils", ""), keyNames(), 0), -1, -1);
        }
        public GuiRenderer renderer() { return renderer; }
        public GuiViewport viewport() { return viewport; }
        public ClientGuiAdapter adapter() { return ADAPTER; }
        public Theme theme() { return ThemeCatalog.defaults().get(1); }
        public KeyNames keyNames() { return key -> "Unbound"; }
        public float deltaSeconds() { return 0; }
        public long nowMillis() { return 0; }
        public void openSettings(GuiModule module) { }
        public void openThemes() { }
        public void openClientInfo() { }
        public void back() { }
        public void close() { }
        public void save() { }
        public void applyTheme(Theme theme) { }
        public void status(String message) { }
        public void copyText(String text) { copied = text; }
    }

    private static final ClientGuiAdapter ADAPTER = new ClientGuiAdapter() {
        public Branding branding() { return Branding.of("PeterUtils", ""); }
        public List<String> categories() { return List.of("General"); }
        public List<GuiModule> modules() { return List.of(); }
        public GuiPreferences preferences() { return null; }
        public List<Theme> themes() { return ThemeCatalog.defaults(); }
        public Theme currentTheme() { return ThemeCatalog.defaultTheme(); }
        public Theme defaultTheme() { return currentTheme(); }
        public void applyTheme(Theme theme) { }
        public void save() { }
        public KeyNames keyNames() { return key -> "Unbound"; }
        public IconProvider iconProvider() { return null; }
    };
}
