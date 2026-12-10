package com.peter.peterutils;

import com.carnage.modernui.core.ClientGuiAdapter;
import com.carnage.modernui.core.GuiHost;
import com.carnage.modernui.core.GuiModule;
import com.carnage.modernui.core.GuiRenderContext;
import com.carnage.modernui.core.GuiRenderer;
import com.carnage.modernui.core.GuiViewport;
import com.carnage.modernui.core.PortableScreen;
import com.carnage.modernui.core.TextCommand;
import com.carnage.modernui.input.KeyNames;
import com.carnage.modernui.screens.ClientInfoScreen;
import com.carnage.modernui.screens.ModernGuiScreen;
import com.carnage.modernui.screens.SettingsScreen;
import com.carnage.modernui.screens.ThemeBrowserScreen;
import com.carnage.modernui.themes.Theme;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayDeque;
import java.util.Deque;

/** Minecraft screen and input bridge for the portable configuration GUI. */
public final class PeterUtilsConfigScreen extends Screen implements GuiHost {
    private static final int BACKSPACE = InputConstants.getKey("key.keyboard.backspace").getValue();
    private static final int SELECT_ALL = InputConstants.getKey("key.keyboard.a").getValue();
    private static final int COPY = InputConstants.getKey("key.keyboard.c").getValue();
    private static final int CUT = InputConstants.getKey("key.keyboard.x").getValue();
    private static final int PASTE = InputConstants.getKey("key.keyboard.v").getValue();

    private final Screen parent;
    private final Deque<PortableScreen> screens = new ArrayDeque<>();
    private final ClientGuiAdapter adapter = new PeterUtilsGuiAdapter(this);
    private GuiViewport viewport;
    private GuiRenderer renderer;
    private long lastFrame;
    private float frameSeconds;
    private long copiedUntil;

    private PeterUtilsConfigScreen(Screen parent) {
        super(Component.literal("PeterUtils"));
        this.parent = parent;
    }

    public static Screen create(Screen parent) { return new PeterUtilsConfigScreen(parent); }

    @Override protected void init() {
        updateViewport();
        lastFrame = 0;
        renderer = new PeterUtilsGuiRenderer(null, font, width, height);
        if (screens.isEmpty()) push(new ModernGuiScreen(this));
    }

    private void updateViewport() {
        var window = minecraft.getWindow();
        viewport = GuiViewport.fromScaled(width, height, window.getGuiScale(), window.getWidth(), window.getHeight());
    }

    private void push(PortableScreen screen) {
        screens.push(screen);
        screen.init();
    }

    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        updateViewport();
        long now = System.nanoTime();
        frameSeconds = lastFrame == 0 ? 0 : Math.min(0.05f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;
        renderer = new PeterUtilsGuiRenderer(graphics, font, width, height);
        var context = new GuiRenderContext(renderer, viewport, theme(), adapter.branding(), keyNames(), frameSeconds);
        screens.getFirst().render(context, virtual(mouseX), virtual(mouseY));
        if (nowMillis() < copiedUntil) {
            graphics.fill(width / 2 - 30, height - 22, width / 2 + 30, height - 6, theme().header);
            graphics.centeredText(font, "Copied", width / 2, height - 18, theme().text);
        }
    }

    private float virtual(double coordinate) { return (float) (coordinate / viewport.designScale); }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return screens.getFirst().mouseClicked(virtual(event.x()), virtual(event.y()),
            MinecraftVersionCompat.portableMouseButton(event.button()), doubleClick);
    }

    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        screens.getFirst().mouseDragged(virtual(event.x()), virtual(event.y()),
            MinecraftVersionCompat.portableMouseButton(event.button()));
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        screens.getFirst().mouseReleased(virtual(event.x()), virtual(event.y()),
            MinecraftVersionCompat.portableMouseButton(event.button()));
        return true;
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY == 0) return false;
        screens.getFirst().mouseScrolled((float) (scrollY * 120));
        return true;
    }

    @Override public boolean keyPressed(KeyEvent event) {
        if (event.hasControlDown() && !event.hasAltDown()) {
            TextCommand command = event.key() == SELECT_ALL ? TextCommand.SELECT_ALL
                : event.key() == COPY ? TextCommand.COPY : event.key() == CUT ? TextCommand.CUT
                : event.key() == PASTE ? TextCommand.PASTE : null;
            if (command != null && screens.getFirst().textCommand(command,
                command == TextCommand.PASTE ? minecraft.keyboardHandler.getClipboard() : "")) return true;
        }
        int navigationKey = event.isEscape() ? 1 : event.key() == BACKSPACE ? 14 : event.isConfirmation() ? 28 : 0;
        return screens.getFirst().keyPressed('\0', navigationKey, event.key());
    }

    @Override public boolean charTyped(CharacterEvent event) {
        if (!event.isAllowedChatCharacter()) return false;
        boolean handled = false;
        for (char character : event.codepointAsString().toCharArray()) {
            handled |= screens.getFirst().keyPressed(character, 0);
        }
        return handled;
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { close(); }
    @Override public GuiRenderer renderer() { return renderer; }
    @Override public GuiViewport viewport() { return viewport; }
    @Override public ClientGuiAdapter adapter() { return adapter; }
    @Override public Theme theme() { return adapter.currentTheme(); }
    @Override public int settingsAccent() {
        var style = GuiStyleConfig.get();
        boolean custom = style.customAccent == null ? style.accentRgb != GuiStyleConfig.DEFAULT_ACCENT : style.customAccent;
        return custom ? 0xFF000000 | style.accentRgb & 0xFFFFFF : GuiHost.super.settingsAccent();
    }
    @Override public KeyNames keyNames() { return adapter.keyNames(); }
    @Override public float deltaSeconds() { return frameSeconds; }
    @Override public long nowMillis() { return System.nanoTime() / 1_000_000; }
    @Override public void openSettings(GuiModule module) { push(new SettingsScreen(this, module)); }
    @Override public void openThemes() { push(new ThemeBrowserScreen(this)); }
    @Override public void openClientInfo() { push(new ClientInfoScreen(this)); }
    @Override public void save() { adapter.save(); }
    @Override public void applyTheme(Theme theme) { adapter.applyTheme(theme); }
    @Override public void status(String message) { adapter.notify(message); }
    @Override public void copyText(String text) {
        minecraft.keyboardHandler.setClipboard(text.replaceAll("(?i)§[0-9a-fk-or]", ""));
        copiedUntil = nowMillis() + 1200;
    }

    @Override public boolean copyTextAt(float x, float y) {
        if (!(renderer instanceof PeterUtilsGuiRenderer guiRenderer)) return false;
        String text = guiRenderer.copyableTextAt(x, y);
        if (text == null) return false;
        copyText(text);
        return true;
    }

    @Override public void back() {
        if (screens.size() == 1) close();
        else screens.pop().onClosed();
    }

    @Override public void close() {
        while (!screens.isEmpty()) screens.pop().onClosed();
        save();
        MinecraftGuiAccess.setScreen(minecraft, parent);
    }
}
