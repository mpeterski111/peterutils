package com.carnage.modernui;

import com.carnage.modernui.core.*;
import com.carnage.modernui.input.KeyNames;
import com.carnage.modernui.input.Keybinds;
import com.carnage.modernui.screens.SettingsScreen;
import com.carnage.modernui.screens.ModernGuiScreen;
import com.carnage.modernui.themes.*;
import java.util.*;

public final class SettingsLayoutChecks {
    public static void main(String[] args) throws Exception {
        for (int width : new int[]{320, 640, 960}) {
            for (int fontHeight : new int[]{9, 13}) checkLayout(width, fontHeight);
        }
        checkScrolling();
        checkCompactLayout();
        checkRanges();
        checkNumericSafety();
        checkPasting();
        checkHeaderControls();
        checkAccentColors();
        check(SettingsTypeface.HEIGHT >= 10 && SettingsTypeface.BASELINE > 0,
            "the bundled settings font loads and supplies usable ink metrics");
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

    private static void checkPasting() throws Exception {
        Host host = new Host(640, 600, new Renderer(13));
        String[] value = {"old"};
        GuiModule module = new GuiModule("paste", "Paste", "", "General", false, () -> true, enabled -> {});
        module.add(new GuiSetting.Text("sound", "Sound ID", false, 128, () -> value[0], next -> value[0] = next));
        SettingsScreen screen = new SettingsScreen(host, module);
        screen.init(); host.draw(screen);
        float[] row = screen.rowHitboxes().getFirst();
        screen.mouseClicked(row[0] + 12, row[1] + 35, 0);
        check(screen.textCommand(TextCommand.SELECT_ALL, ""), "editing text accepts select-all");
        screen.textCommand(TextCommand.PASTE, "minecraft:entity.experience_orb.pickup");
        screen.textCommand(TextCommand.COPY, "");
        check(host.copied.equals("minecraft:entity.experience_orb.pickup"), "paste and copy use the active text buffer");
        screen.keyPressed('\0', 28);
        check(value[0].equals(host.copied), "pasted text commits to the setting");
        screen.mouseClicked(row[0] + 12, row[1] + 35, 0);
        screen.textCommand(TextCommand.CUT, "");
        screen.textCommand(TextCommand.PASTE, "abc\u0000\ndef");
        screen.keyPressed('\0', 28);
        check(value[0].equals("abc def"), "clipboard control characters cannot leak into a single-line field");
        check(ClipboardText.clean("A\uD83D\uDE00B", 2, character -> true).equals("A"), "length limits do not split Unicode pairs");

        double[] number = {5};
        GuiModule numeric = new GuiModule("number", "Number", "", "General", false, () -> true, enabled -> {});
        numeric.add(new GuiSetting.Number("cps", "CPS", 1, 20, false, " CPS", () -> number[0], next -> number[0] = next));
        SettingsScreen numbers = new SettingsScreen(host, numeric);
        numbers.init(); host.draw(numbers);
        row = numbers.rowHitboxes().getFirst();
        float right = numbers.panelX() + numbers.panelWidth() - 15;
        numbers.mouseClicked(right, row[1] + 13, 0, true);
        check(numbers.textCommand(TextCommand.PASTE, "16.8 CPS"), "numeric editors accept pasted copied values");
        numbers.keyPressed('\0', 28);
        check(number[0] == 16.8, "pasted decimal numbers commit without their display suffix");
        numbers.mouseClicked(right, row[1] + 13, 0, true);
        numbers.textCommand(TextCommand.PASTE, "NaN");
        numbers.keyPressed('\0', 28);
        check(number[0] == 16.8, "invalid pasted numbers preserve the previous value");

        ModernGuiScreen browser = new ModernGuiScreen(host);
        browser.init();
        browser.mouseClicked(browser.searchX() + 4, browser.panelY() + 8, 0);
        check(browser.textCommand(TextCommand.PASTE, "dragon"), "the module search accepts paste");
        check(browser.query().equals("dragon"), "search updates from clipboard input");
        browser.textCommand(TextCommand.SELECT_ALL, "");
        browser.textCommand(TextCommand.PASTE, "storm");
        check(browser.query().equals("storm"), "select-all replaces the previous search");
        try (var input = SettingsLayoutChecks.class.getResourceAsStream("/com/peter/peterutils/PeterUtilsConfigScreen.class")) {
            check(input != null, "Minecraft GUI bridge exists");
            var calls = java.lang.classfile.ClassFile.of().parse(input.readAllBytes()).methods().stream()
                .filter(method -> method.methodName().equalsString("keyPressed"))
                .flatMap(method -> method.code().stream()).flatMap(code -> code.elementStream())
                .filter(element -> element instanceof java.lang.classfile.instruction.InvokeInstruction)
                .map(element -> (java.lang.classfile.instruction.InvokeInstruction) element).toList();
            check(calls.stream().anyMatch(call -> call.name().equalsString("getClipboard"))
                && calls.stream().anyMatch(call -> call.name().equalsString("textCommand")), "Ctrl shortcuts are forwarded from Minecraft to portable editors");
        }
    }

    private static void checkNumericSafety() {
        double[] value = {8};
        GuiSetting.Number number = new GuiSetting.Number("test", "Test", 1, 20, false, "", () -> value[0], next -> value[0] = next);
        for (double invalid : new double[]{Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            number.set(invalid);
            check(value[0] == 8, "invalid numeric input does not overwrite a setting");
        }
        number.setProgress(Float.NaN);
        check(value[0] == 8, "invalid pointer progress does not overwrite a setting");
        value[0] = -10;
        check(number.progress() == 0, "saved values below the slider range stay inside the bar");
        value[0] = 99;
        check(number.progress() == 1, "saved values above the slider range stay inside the bar");
        value[0] = Double.NaN;
        check(number.progress() == 0, "invalid saved values do not produce invalid render coordinates");
        number.set(9.876);
        check(value[0] == 9.88, "valid manual values still round to two decimal places");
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
            Renderer.Text label = host.renderer.find(i == 3 ? "Style - Compact" : module.settings.get(i).label);
            float expectedY = i == 0 ? box[1] + 13 : i == 1 ? box[1] + 6 : box[1] + (box[3] - fontHeight) / 2;
            check(Math.abs(label.y() - expectedY) < 0.01, "labels align to their control band using font height");
            if (i > 0) check(box[1] - boxes.get(i - 1)[1] >= boxes.get(i - 1)[3], "form rows never overlap");
            check(box[0] >= screen.contentLeft(), "rows stay inside the panel");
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
        float sliderStart = screen.panelX() + 12;
        float sliderEnd = screen.panelX() + screen.panelWidth() - 12;
        screen.mouseClicked(sliderStart + 2, boxes.get(0)[1] + 39, 0);
        screen.mouseDragged(sliderEnd, boxes.get(0)[1] + 39, 0);
        screen.mouseReleased(right, boxes.get(0)[1] + 39, 0);
        check(number[0] == 250, "inline slider drag reaches its maximum");
        screen.mouseClicked(right, boxes.get(1)[1] + 36, 0);
        screen.keyPressed('X', 0); host.draw(screen);
        check(host.renderer.texts.stream().anyMatch(text -> text.value().endsWith("|")), "long text edits keep the cursor visible");
        screen.mouseClicked(right, boxes.get(1)[1] + 36, 1);
        check((longText + "X").equals(host.copied), "copying an active edit uses its full buffer");
        screen.keyPressed('\0', 1);
        screen.mouseClicked(right, boxes.get(3)[1] + 12, 0); host.draw(screen);
        float[] option = screen.modeOptionHitboxes().get(1);
        screen.mouseClicked(option[0] + 8, option[1] + 7, 1);
        check("Detailed".equals(host.copied) && actions[0] == 0, "right-clicking an option copies without selecting it");
        screen.mouseClicked(option[0] + 8, option[1] + 7, 0);
        check(actions[0] == 1, "left-click dropdown selection still works");
    }
    static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }

    private static void checkAccentColors() {
        Host host = new Host(640, 600, new Renderer(13));
        GuiModule module = new GuiModule("accent", "Accent", "", "General", false, () -> true, value -> {});
        module.add(new GuiSetting.Toggle("toggle", "Toggle", () -> true, value -> {}));
        module.add(new GuiSetting.Number("number", "Number", 0, 100, true, "", () -> 50, value -> {}));
        module.add(new GuiSetting.Mode("mode", "Mode", List.of("One", "Two"), () -> "One", value -> {}));
        SettingsScreen screen = new SettingsScreen(host, module);
        screen.init();
        for (int color : new int[]{0x1565C0, 0x000000, 0xFFFFFF, 0x1935D0C0}) {
            host.accent = color;
            host.draw(screen);
            int opaque = 0xFF000000 | color & 0xFFFFFF;
            check(host.renderer.paints.stream().filter(paint -> paint == opaque).count() > 4,
                "the selected accent reaches the header, toggle and slider controls");
            check(!host.renderer.paints.contains(0xFFE86098), "custom accents replace every fixed pink highlight");
            float[] mode = screen.rowHitboxes().get(2);
            screen.mouseClicked(mode[0] + 15, mode[1] + 15, 0); host.draw(screen);
            check(!host.renderer.paints.contains(0xFFE86098), "dropdown highlights use the selected accent");
            screen.keyPressed('\0', 1);
        }
        check(ColorUtil.headerInk(0xFF000000, 0xFF30232B) == 0xFFF4F4F4, "dark accents receive light header text");
        check(ColorUtil.headerInk(0xFFFFFFFF, 0xFF30232B) == 0xFF30232B, "light accents receive dark header text");
    }

    private static void checkRanges() {
        Host host = new Host(640, 600, new Renderer(13));
        double[] values = {8, 14}; boolean[] visible = {true};
        GuiModule module = new GuiModule("range", "Range", "", "General", false, () -> true, value -> {});
        module.add(new GuiSetting.Toggle("show", "Show minimum", () -> visible[0], value -> visible[0] = value));
        module.add(new GuiSetting.Number("min", "Min CPS", 1, 20, false, " CPS", () -> values[0], value -> values[0] = value)
            .visibleWhen(() -> visible[0]));
        module.add(new GuiSetting.Number("max", "Max CPS", 1, 20, false, " CPS", () -> values[1], value -> values[1] = value));
        SettingsScreen screen = new SettingsScreen(host, module);
        screen.init(); host.draw(screen);
        check(screen.visibleRows().size() == 2 && screen.visibleRows().get(1) instanceof GuiSetting.Range,
            "matching visible min/max settings form one range");
        GuiSetting.Range range = (GuiSetting.Range)screen.visibleRows().get(1);
        check(range.label.equals("CPS") && range.display(range.lower).equals("8.0"), "range labels retain the original units");
        float[] row = screen.rowHitboxes().get(1);
        float left = screen.panelX() + 12, width = screen.panelWidth() - 24;
        float y = row[1] + 39;
        screen.mouseClicked(left + width * 7 / 19, y, 0);
        screen.mouseDragged(left + width, y, 0); screen.mouseReleased(left + width, y, 0);
        check(values[0] == 14 && values[1] == 14, "lower handle cannot cross the upper value");
        host.draw(screen);
        screen.mouseClicked(left + width, y, 0);
        screen.mouseDragged(left, y, 0); screen.mouseReleased(left, y, 0);
        check(values[0] == 14 && values[1] == 14, "upper handle cannot cross the lower value");
        host.draw(screen);
        float right = screen.panelX() + screen.panelWidth() - 8;
        screen.mouseClicked(right - 85, row[1] + 12, 0, true);
        for (char ch : "9.5".toCharArray()) screen.keyPressed(ch, 0);
        screen.keyPressed('\0', 28);
        check(values[0] == 9.5 && values[1] == 14, "manual editing targets the lower setting only");
        host.draw(screen);
        screen.mouseClicked(right - 23, row[1] + 12, 0, true);
        for (char ch : "18.2".toCharArray()) screen.keyPressed(ch, 0);
        screen.keyPressed('\0', 28);
        check(values[0] == 9.5 && values[1] == 18.2, "manual editing targets the upper setting only");
        host.draw(screen);
        screen.mouseClicked(right - 85, row[1] + 12, 1);
        check(host.copied.equals("9.5 CPS"), "each range value can be copied independently");
        screen.mouseClicked(screen.panelX() + 12, screen.rowHitboxes().getFirst()[1] + 15, 0);
        host.draw(screen);
        check(screen.visibleRows().size() == 2 && screen.visibleRows().get(1) instanceof GuiSetting.Number,
            "a visible bound remains accessible when its paired setting is hidden");
        check(values[0] == 9.5 && values[1] == 18.2, "changing visibility does not alter numeric values");
    }

    private static void checkHeaderControls() {
        Host host = new Host(640, 400, new Renderer(13));
        boolean[] enabled = {true}; int[] bind = {Keybinds.NONE};
        GuiModule module = new GuiModule("header", "Header", "", "General", false, () -> enabled[0], value -> enabled[0] = value);
        module.add(new GuiSetting.Keybind("bind", "Keybind", () -> bind[0], value -> bind[0] = value));
        SettingsScreen screen = new SettingsScreen(host, module);
        screen.init(); host.draw(screen);
        float right = screen.panelX() + screen.panelWidth();
        screen.mouseClicked(screen.panelX() + 20, screen.panelY() + 15, 0);
        check(!enabled[0], "clicking the module name disables it");
        screen.mouseClicked(screen.panelX() + 20, screen.panelY() + 15, 0);
        check(enabled[0], "clicking the module name again enables it");
        screen.mouseClicked(right - 46, screen.panelY() + 15, 0);
        screen.keyPressed('\0', 0, 42);
        check(bind[0] == 42 && enabled[0], "header bind button starts capture without toggling the module");
        screen.mouseClicked(right - 19, screen.panelY() + 16, 0); host.draw(screen);
        screen.mouseClicked(right - 100, screen.panelY() + 46, 1);
        check(host.copied.equals("Enabled") && enabled[0], "copying a menu entry does not activate it");
        screen.mouseClicked(right - 100, screen.panelY() + 46, 0);
        check(!enabled[0], "header menu controls the module state");
        screen.mouseClicked(right - 19, screen.panelY() + 16, 0); host.draw(screen);
        screen.mouseClicked(right - 100, screen.panelY() + 94, 0);
        check(host.backs == 1, "header menu can return to the module browser");
        GuiModule noBind = new GuiModule("plain", "No binding", "", "General", false, () -> enabled[0], value -> enabled[0] = value);
        SettingsScreen plain = new SettingsScreen(host, noBind);
        plain.init(); host.draw(plain);
        plain.mouseClicked(plain.panelX() + plain.panelWidth() - 46, plain.panelY() + 15, 0);
        check(!enabled[0], "modules without a binding must not toggle when the binding icon is clicked");
    }

    private static void checkCompactLayout() {
        Host host = new Host(640, 240, new Renderer(12));
        GuiModule module = new GuiModule("small", "Compact module", "", "General", false, () -> true, value -> {});
        module.add(new GuiSetting.Toggle("toggle", "Toggle", () -> false, value -> {}));
        module.add(new GuiSetting.Color("color", "Color", () -> 0xFFFFFFFF, value -> {}));
        module.add(new GuiSetting.Keybind("bind", "Bind", () -> -1, value -> {}));
        module.add(new GuiSetting.Action("run", "Run", () -> {}));
        SettingsScreen screen = new SettingsScreen(host, module);
        screen.init(); host.draw(screen);
        check(screen.rowHitboxes().size() == 4, "all compact controls fit on a short window");
        check(screen.panelHeight() < 180, "a short page sizes to its contents");
        check(screen.bodyBottom() <= screen.panelY() + screen.panelHeight(), "settings stay inside the panel");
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
        screen.mouseClicked(screen.panelX() + screen.panelWidth() - 22, last[1] + 12, 1);
        check("39 ms".equals(host.copied), "copying uses the scrolled row");
    }

    static class Renderer implements GuiRenderer {
        record Text(String value, float x, float y) { }
        final int fontHeight;
        final List<Text> texts = new ArrayList<>();
        final List<Integer> paints = new ArrayList<>();
        Renderer(int fontHeight) { this.fontHeight = fontHeight; }
        Text find(String value) { return texts.stream().filter(t -> t.value.equals(value)).reduce((first, second) -> second).orElseThrow(); }
        public void background(Theme theme) { texts.clear(); paints.clear(); }
        public void beginFrame(GuiViewport viewport) { }
        public void endFrame() { }
        public void roundedRect(float x, float y, float w, float h, float r, int color) { paints.add(color); }
        public void circle(float x, float y, float r, int color) { paints.add(color); }
        public void text(String text, float x, float y, int color) { texts.add(new Text(text, x, y)); paints.add(color); }
        public int textWidth(String text) { return text.length() * 6; }
        public float textHeight() { return fontHeight; }
        public void pushClip(float x, float y, float w, float h) { }
        public void popClip() { }
    }

    static final class Host implements GuiHost {
        final GuiViewport viewport;
        final Renderer renderer;
        String copied = "";
        int backs;
        int accent = 0xFFE86098;
        Host(int w, int h, Renderer renderer) { this.viewport = GuiViewport.of(w, h); this.renderer = renderer; }
        void draw(SettingsScreen screen) {
            screen.render(new GuiRenderContext(renderer, viewport, theme(), Branding.of("PeterUtils", ""), keyNames(), 0), -1, -1);
        }
        public GuiRenderer renderer() { return renderer; }
        public GuiViewport viewport() { return viewport; }
        public ClientGuiAdapter adapter() { return ADAPTER; }
        public Theme theme() { return ThemeCatalog.defaults().get(1); }
        public int settingsAccent() { return accent; }
        public KeyNames keyNames() { return key -> "Unbound"; }
        public float deltaSeconds() { return 0; }
        public long nowMillis() { return 0; }
        public void openSettings(GuiModule module) { }
        public void openThemes() { }
        public void openClientInfo() { }
        public void back() { backs++; }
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
        public GuiPreferences preferences() { return new MemoryPreferences(); }
        public List<Theme> themes() { return ThemeCatalog.defaults(); }
        public Theme currentTheme() { return ThemeCatalog.defaultTheme(); }
        public Theme defaultTheme() { return currentTheme(); }
        public void applyTheme(Theme theme) { }
        public void save() { }
        public KeyNames keyNames() { return key -> "Unbound"; }
        public IconProvider iconProvider() { return null; }
    };
}
