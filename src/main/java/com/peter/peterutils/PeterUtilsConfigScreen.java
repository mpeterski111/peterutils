package com.peter.peterutils;

import com.mojang.blaze3d.platform.InputConstants;
import com.peter.peterutils.general.autoclicker.AutoclickerConfig;
import com.peter.peterutils.general.chat.ChatConfig;
import com.peter.peterutils.f7.storm.StormConfig;
import com.peter.peterutils.f7.autoss.AutoSSConfig;
import com.peter.peterutils.general.blockbreaksound.BlockBreakSoundConfig;
import com.peter.peterutils.dungeons.fastleap.DungeonClass;
import com.peter.peterutils.dungeons.fastleap.FastLeapConfig;
import com.peter.peterutils.general.hidetooltip.HideTooltipConfig;
import com.peter.peterutils.dungeons.m4macro.M4MacroConfig;
import com.peter.peterutils.general.partykick.KickListManager;
import com.peter.peterutils.f7.terminaltimes.TerminalTimes;
import com.peter.peterutils.f7.terminaltimes.TerminalTimesConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Centered, responsive settings dashboard. Left click toggles; right click opens module settings. */
public class PeterUtilsConfigScreen extends Screen {
    private static final int SHADE = 0xB5101117;
    private static final int SURFACE = 0xF0161820;
    private static final int HEADER = 0xFF20232E;
    private static final int MODULE = 0xFF1B1E27;
    private static final int SETTING = 0xFF171921;
    private static final int HOVER = 0xFF292D39;
    private static final int ENABLED = 0xFF7C5CFC;
    private static final int ENABLED_HOVER = 0xFFA991FF;
    private static final int BORDER = 0xFF343846;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int MUTED = 0xFFAEB3C2;
    private static final int DIM = 0xFF747B8D;
    private static final int GAP = 8, HEADER_H = 26, ROW_H = 24;

    private static final int[][] CATEGORY_MODULES = {{0, 1, 5, 6, 8, 11, 16, 17, 18}, {3, 4, 13, 14, 15, 19, 20}, {2, 7, 9, 10, 12}, {21}};
    private static final String[] CATEGORY_NAMES = {"General", "Dungeon", "Floor 7", "GUI Style"};
    private static final String[] MODULE_NAMES = {
        "Autoclicker", "Hide Tooltip", "AutoSS", "M4 Macro", "FastLeap", "Party Kick",
        "Block Break Sound", "Terminal Times", "Chat", "Storm Timer", "Term Reminder", "CPS Counter", "Lights Helper",
        "Invincibility Timers", "Relic Aura", "Relic Triggerbot", "Bind Slot", "Lock Item", "Chat Macros",
        "Secret Timers", "Relic Timer", "GUI Style"
    };

    private final Screen parent;
    private final M4MacroConfig m4 = M4MacroConfig.get();
    private final HideTooltipConfig hide = HideTooltipConfig.get();
    private final AutoSSConfig ss = AutoSSConfig.get();
    private final AutoclickerConfig click = AutoclickerConfig.get();
    private final com.peter.peterutils.general.autoclicker.CpsCounterConfig counter = com.peter.peterutils.general.autoclicker.CpsCounterConfig.get();
    private final BlockBreakSoundConfig blockSound = BlockBreakSoundConfig.get();
    private final FastLeapConfig leap = PeterUtilsClient.getFastLeapConfig();
    private final boolean[] expanded = new boolean[MODULE_NAMES.length];
    private final int[] categoryScroll = new int[CATEGORY_NAMES.length];
    private final int[] categoryMaxScroll = new int[CATEGORY_NAMES.length];
    private final List<ModuleHitbox> moduleHitboxes = new ArrayList<>();
    private final List<SettingLabel> settingLabels = new ArrayList<>();
    private final List<CategoryBox> categoryBoxes = new ArrayList<>();
    private KeybindButton rebinding;
    private int layoutTop;
    private int layoutBottom;
    private int selectedCategory;
    private int contentX, contentW;
    private List<String> dropdownOptions = List.of();
    private IntConsumer dropdownSelect;
    private int dropdownX, dropdownY, dropdownW;

    private PeterUtilsConfigScreen(Screen parent) {
        super(Component.literal("PeterUtils"));
        this.parent = parent;
    }

    public static Screen create(Screen parent) { return new PeterUtilsConfigScreen(parent); }

    @Override protected void init() { rebuildGui(); }

    private void rebuildGui() {
        clearWidgets();
        moduleHitboxes.clear();
        settingLabels.clear();
        categoryBoxes.clear();
        rebinding = null;
        dropdownOptions = List.of();

        layoutTop = 34;
        layoutBottom = Math.max(layoutTop + HEADER_H + ROW_H, height - 28);
        int totalW = Math.min(620, Math.max(280, width - 32));
        int startX = (width - totalW) / 2;
        int sidebarW = Math.min(132, Math.max(88, totalW / 4));
        contentX = startX + sidebarW + GAP;
        contentW = totalW - sidebarW - GAP;

        for (int category = 0; category < CATEGORY_NAMES.length; category++) {
            categoryBoxes.add(new CategoryBox(startX, layoutTop + category * (ROW_H + 4), sidebarW));
        }

        int category = selectedCategory;
        int firstWidget = children().size();
        int contentHeight = categoryContentHeight(category, contentW);
        categoryMaxScroll[category] = Math.max(0, layoutTop + HEADER_H + contentHeight - layoutBottom);
        categoryScroll[category] = Math.max(0, Math.min(categoryScroll[category], categoryMaxScroll[category]));
        int y = layoutTop + HEADER_H - categoryScroll[category];
        for (int module : CATEGORY_MODULES[category]) {
            moduleHitboxes.add(new ModuleHitbox(module, category, contentX, y, contentW));
            y += ROW_H;
            if (module == 18) {
                settingLabels.add(new SettingLabel(contentX, y, contentW, ROW_H, category, "Usage: /pa macros or /pu macros"));
                y += ROW_H;
            }
            if (expanded[module]) y = addSettings(module, category, contentX, y, contentW);
        }
        for (int i = firstWidget; i < children().size(); i++) {
            if (children().get(i) instanceof net.minecraft.client.gui.components.AbstractWidget widget) {
                widget.visible = widget.getY() >= layoutTop + HEADER_H && widget.getBottom() <= layoutBottom;
                widget.active = widget.visible;
            }
        }
    }

    private int settingHeight(int module, int setting, int width) {
        return module == 5 || (module == 12 && setting == 4)
            || (module == 6 && setting == 0)
            || font.width(settingNames(module)[setting]) + controlWidth(module, setting) + 10 > width ? ROW_H * 2 : ROW_H;
    }

    private int controlWidth(int module, int setting) {
        if (module == 16 && setting == 1) return 96;
        if (module == 8 || (module == 9 && (setting == 1 || setting == 2 || setting == 4))
            || (module == 12 && (setting == 0 || setting == 2 || setting == 3))
            || (module == 7 && setting < 3)
            || module == 13 || (module == 19 && setting == 0) || (module == 4 && setting == 6)
            || (module == 2 && (setting == 3 || setting == 4 || setting == 5 || setting == 6
                || setting == 8 || setting == 9 || setting == 10))) return 30;
        return module == 9 && setting == 0 ? 56 : 92;
    }

    private int categoryContentHeight(int category, int width) {
        int height = CATEGORY_MODULES[category].length * ROW_H;
        if (category == 0) height += ROW_H * 2;
        for (int module : CATEGORY_MODULES[category]) if (expanded[module]) {
            for (int i = 0; i < settingNames(module).length; i++) height += settingHeight(module, i, width);
        }
        return height;
    }

    private int addSettings(int module, int category, int x, int y, int w) {
        String[] names = settingNames(module);
        for (int i = 0; i < names.length; i++) {
            int rowHeight = settingHeight(module, i, w);
            settingLabels.add(new SettingLabel(x, y, w, rowHeight, category, names[i]));
            addSettingControl(module, i, x, y + rowHeight - ROW_H, w);
            y += rowHeight;
        }
        return y;
    }

    private void addSettingControl(int module, int setting, int x, int y, int w) {
        int controlW = controlWidth(module, setting);
        int controlX = x + w - controlW - 10;
        int controlY = y + (ROW_H - 13) / 2;
        switch (module) {
            case 21 -> {
                var cfg = GuiStyleConfig.get();
                if (setting == 0) addRenderableWidget(new FlatButton(controlX, controlY, controlW, 13,
                    String.format("#%06X", cfg.accentRgb & 0xFFFFFF), () -> minecraft.gui.setScreen(
                        new CpsColorPickerScreen(this, "Settings Accent Color", () -> cfg.accentRgb,
                            rgb -> cfg.accentRgb = rgb, cfg::save))));
                else addRenderableWidget(new FlatButton(controlX, controlY, controlW, 13,
                    String.format("#%06X", cfg.enabledTextRgb & 0xFFFFFF), () -> minecraft.gui.setScreen(
                        new CpsColorPickerScreen(this, "Enabled Module Text", () -> cfg.enabledTextRgb,
                            rgb -> cfg.enabledTextRgb = rgb, cfg::save))));
            }
            case 20 -> {
                var cfg = com.peter.peterutils.dungeons.relic.RelicConfig.get();
                if (setting == 0) addRenderableWidget(new FlatButton(controlX, controlY, controlW, 13,
                    "Edit", () -> { saveAll(); minecraft.gui.setScreen(new PeterUtilsHudScreen()); }));
                else if (setting == 1) addRenderableWidget(new SmallToggle(controlX, controlY, controlW, 13,
                    cfg.timerTransparentBackground, v -> { cfg.timerTransparentBackground = v; cfg.save(); }));
                else addRenderableWidget(new FlatButton(controlX, controlY, controlW, 13,
                    String.format("#%06X", cfg.timerTextRgb & 0xFFFFFF), () -> minecraft.gui.setScreen(
                        new CpsColorPickerScreen(this, "Relic Timer Color", () -> cfg.timerTextRgb,
                            rgb -> cfg.timerTextRgb = rgb, cfg::save))));
            }
            case 19 -> {
                var cfg = com.peter.peterutils.dungeons.secrettimers.SecretTimersConfig.get();
                if (setting == 0) addRenderableWidget(new SmallToggle(controlX, controlY, controlW, 13,
                    cfg.showTitle, v -> { cfg.showTitle = v; cfg.save(); }));
                else if (setting == 1) addDropdown(controlX, controlY, controlW,
                    cfg.timingMode == 1 ? "Room Time" : "Secrets Taken",
                    List.of("Secrets Taken", "Room Time"), v -> { cfg.timingMode = v; cfg.save(); });
                else if (setting == 2) addRenderableWidget(new FlatButton(controlX, controlY, controlW, 13,
                    "Edit", () -> { saveAll(); minecraft.gui.setScreen(new PeterUtilsHudScreen()); }));
                else addRenderableWidget(new FlatButton(controlX, controlY, controlW, 13,
                    String.format("#%06X", cfg.textRgb & 0xFFFFFF), () -> minecraft.gui.setScreen(
                        new CpsColorPickerScreen(this, "Secret Timer Color", () -> cfg.textRgb,
                            rgb -> cfg.textRgb = rgb, cfg::save))));
            }
            case 18 -> {
                addRenderableWidget(new FlatButton(controlX, controlY, controlW, 13,
                    "Open", () -> minecraft.gui.setScreen(new MultiChatMacrosScreen())));
            }
            case 16 -> {
                var cfg = com.peter.peterutils.general.slotlocking.SlotLockingConfig.get();
                if (setting == 0) addKeybind(controlX, controlY, controlW, cfg.bindSlotKeyCode,
                    v -> { cfg.bindSlotKeyCode = v; cfg.save(); });
                else addDropdown(controlX, controlY, controlW,
                    List.of("Always On", "Hover Line", "Hover Only").get(Math.max(0, Math.min(2, cfg.bindRenderMode))),
                    List.of("Always On", "Hover Line", "Hover Only"),
                    v -> { cfg.bindRenderMode = v; cfg.save(); });
            }
            case 17 -> {
                var cfg = com.peter.peterutils.general.slotlocking.SlotLockingConfig.get();
                if (setting == 0) addKeybind(controlX, controlY, controlW, cfg.lockItemKeyCode,
                    v -> { cfg.lockItemKeyCode = v; cfg.save(); });
                else if (setting == 1) addRenderableWidget(new SmallToggle(controlX, controlY, controlW, 13,
                    cfg.hotbarStars, v -> { cfg.hotbarStars = v; cfg.save(); }));
                else addRenderableWidget(new FlatButton(controlX, controlY, controlW, 13,
                    String.format("#%06X", cfg.starRgb & 0xFFFFFF), () -> minecraft.gui.setScreen(
                        new CpsColorPickerScreen(this, "Locked Item Star Color", () -> cfg.starRgb,
                            rgb -> cfg.starRgb = rgb, cfg::save))));
            }
            case 14 -> {
                var cfg = com.peter.peterutils.dungeons.relic.RelicConfig.get();
                if (setting == 0) addRenderableWidget(new IntSlider(controlX, controlY, controlW, 13,
                    1, 6, cfg.auraRange, v -> { cfg.auraRange = v; cfg.save(); }, " blocks"));
                else addRenderableWidget(new IntSlider(controlX, controlY, controlW, 13,
                    50, 500, cfg.auraDelayMs, v -> { cfg.auraDelayMs = v; cfg.save(); }, "ms"));
            }
            case 15 -> {
                var cfg = com.peter.peterutils.dungeons.relic.RelicConfig.get();
                addRenderableWidget(new IntSlider(controlX, controlY, controlW, 13,
                    50, 500, cfg.triggerbotDelayMs, v -> { cfg.triggerbotDelayMs = v; cfg.save(); }, "ms"));
            }
            case 12 -> {
                var cfg = com.peter.peterutils.f7.lightshelper.LightsHelperConfig.get();
                if (setting == 0) addRenderableWidget(new SmallToggle(controlX, controlY, controlW, 13,
                    cfg.highlight, v -> { cfg.highlight = v; cfg.save(); }));
                else if (setting == 1) addRenderableWidget(new FlatButton(controlX, controlY, controlW, 13,
                    String.format("#%06X", cfg.highlightRgb & 0xFFFFFF), () -> minecraft.gui.setScreen(
                        new CpsColorPickerScreen(this, "Lights Highlight Color", () -> cfg.highlightRgb,
                            rgb -> cfg.highlightRgb = rgb, cfg::save))));
                else if (setting == 2) addRenderableWidget(new SmallToggle(controlX, controlY, controlW, 13,
                    cfg.customSound, v -> { cfg.customSound = v; cfg.save(); }));
                else if (setting == 3) addRenderableWidget(new SmallToggle(controlX, controlY, controlW, 13,
                    cfg.muteVanilla, v -> { cfg.muteVanilla = v; cfg.save(); }));
                else if (setting == 4) addTextField(x + 18, controlY, w - 36, cfg.soundId,
                    v -> { cfg.soundId = v; cfg.save(); }, 256);
                else if (setting == 5) addRenderableWidget(new IntSlider(controlX, controlY, controlW, 13,
                    0, 200, cfg.volumePercent, v -> { cfg.volumePercent = v; cfg.save(); }, "%"));
                else if (setting == 6) addRenderableWidget(new IntSlider(controlX, controlY, controlW, 13,
                    50, 200, cfg.pitchPercent, v -> { cfg.pitchPercent = v; cfg.save(); }, "%"));
                else addRenderableWidget(new FlatButton(controlX, controlY, controlW, 13,
                    "Play", com.peter.peterutils.f7.lightshelper.LightsHelper::previewSound));
            }
            case 13 -> {
                var cfg = com.peter.peterutils.dungeons.invincibility.InvincibilityConfig.get();
                boolean value = switch (setting) {
                    case 0 -> cfg.showSpirit;
                    case 1 -> cfg.showBonzo;
                    case 2 -> cfg.showPhoenix;
                    case 3 -> cfg.showReady;
                    default -> cfg.showTitle;
                };
                addRenderableWidget(new SmallToggle(controlX, controlY, controlW, 13, value, v -> {
                    switch (setting) {
                        case 0 -> cfg.showSpirit = v;
                        case 1 -> cfg.showBonzo = v;
                        case 2 -> cfg.showPhoenix = v;
                        case 3 -> cfg.showReady = v;
                        default -> cfg.showTitle = v;
                    }
                    cfg.save();
                }));
            }
            case 10 -> {
                var cfg = com.peter.peterutils.f7.termreminder.TermReminderConfig.get();
                if (setting == 0) addRenderableWidget(new FlatButton(controlX, controlY, controlW, 13,
                    "Edit", () -> { saveAll(); minecraft.gui.setScreen(new PeterUtilsHudScreen()); }));
                else if (setting == 1) addRenderableWidget(new FlatButton(controlX, controlY, controlW, 13,
                    String.format("#%06X", cfg.textRgb & 0xFFFFFF), () -> minecraft.gui.setScreen(
                        new CpsColorPickerScreen(this, "Term Reminder Color", () -> cfg.textRgb,
                            rgb -> cfg.textRgb = rgb, cfg::save))));
                else addRenderableWidget(new SmallToggle(x + w - 40, controlY, 30, 13,
                    cfg.centered, v -> { cfg.centered = v; cfg.save(); }));
            }
            case 0 -> {
                if (setting == 0) addDropdown(controlX, controlY, controlW, click.mode.displayName(),
                    Arrays.stream(AutoclickerConfig.RandomizationMode.values()).map(AutoclickerConfig.RandomizationMode::displayName).toList(),
                    index -> click.mode = AutoclickerConfig.RandomizationMode.values()[index]);
                else if (setting == 1) addRenderableWidget(new IntSlider(controlX, controlY, controlW, 13, 1, 20, click.minCps, v -> {
                    click.minCps = v;
                    if (click.maxCps < v) click.maxCps = v;
                }, " CPS"));
                else if (setting == 2) addRenderableWidget(new IntSlider(controlX, controlY, controlW, 13, 1, 20, click.maxCps, v -> {
                    click.maxCps = v;
                    if (click.minCps > v) click.minCps = v;
                }, " CPS"));
                else if (setting == 3) addKeybind(controlX, controlY, controlW, click.toggleKeyCode, v -> click.toggleKeyCode = v);
            }
            case 11 -> {
                if (setting == 0) addDropdown(controlX, controlY, controlW, counter.cpsCounterStyle.example(),
                    List.of("0 CPS", "0", "CPS: 0"), index -> counter.cpsCounterStyle = AutoclickerConfig.CpsCounterStyle.values()[index + 1]);
                else if (setting == 1) addRenderableWidget(new IntSlider(controlX, controlY, controlW, 13, 0, 100,
                    counter.cpsBackgroundTransparency, v -> counter.cpsBackgroundTransparency = v, "%"));
                else addRenderableWidget(new FlatButton(controlX, controlY, controlW, 13,
                    String.format("#%06X", counter.cpsTextRgb), () -> minecraft.gui.setScreen(new CpsColorPickerScreen(this))));
            }
            case 1 -> addKeybind(controlX, controlY, controlW, hide.toggleKeyCode, v -> hide.toggleKeyCode = v);
            case 2 -> {
                if (setting == 0) addAutoSsField(controlX, controlY, controlW, String.valueOf(ss.delay), v -> {
                    try { ss.delay = Math.max(0, Integer.parseInt(v)); } catch (NumberFormatException ignored) { }
                }, 10, "250", true);
                else if (setting == 1) addRenderableWidget(new IntSlider(controlX, controlY, controlW, 13, 1, 10,
                    ss.startClicks, v -> ss.startClicks = v, ""));
                else if (setting == 2) addRenderableWidget(new IntSlider(controlX, controlY, controlW, 13, 1, 25,
                    ss.startClickDelay, v -> ss.startClickDelay = v, "t"));
                else if (setting == 3) addRenderableWidget(new SmallToggle(x + w - 40, controlY, 30, 13, ss.noSwing, v -> ss.noSwing = v));
                else if (setting == 4) addRenderableWidget(new SmallToggle(controlX, controlY, controlW, 13, ss.rotations, v -> ss.rotations = v));
                else if (setting == 5) addRenderableWidget(new SmallToggle(controlX, controlY, controlW, 13, ss.noRotate, v -> ss.noRotate = v));
                else if (setting == 6) addRenderableWidget(new SmallToggle(controlX, controlY, controlW, 13,
                    ss.showNoRotateToPlayers, v -> ss.showNoRotateToPlayers = v));
                else if (setting == 7) addRenderableWidget(new IntSlider(controlX, controlY, controlW, 13, 1, 90,
                    ss.rotationSpeed, v -> ss.rotationSpeed = v, " deg/t"));
                else if (setting == 8) addRenderableWidget(new SmallToggle(controlX, controlY, controlW, 13, ss.ssSkip, v -> ss.ssSkip = v));
                else if (setting == 9) addRenderableWidget(new SmallToggle(controlX, controlY, controlW, 13, ss.blockWrongClicks, v -> ss.blockWrongClicks = v));
                else addRenderableWidget(new SmallToggle(controlX, controlY, controlW, 13, ss.autoStartOnAim, v -> ss.autoStartOnAim = v));
            }
            case 3 -> addKeybind(controlX, controlY, controlW, m4.toggleKeyCode, v -> m4.toggleKeyCode = v);
            case 4 -> {
                if (setting < 6) addClassCycle(controlX, controlY, controlW, "P" + setting);
                else addRenderableWidget(new SmallToggle(controlX, controlY, controlW, 13,
                    leap.showLeapMessage, v -> leap.showLeapMessage = v));
            }
            case 5 -> {
                var entries = new ArrayList<>(KickListManager.getAll().entrySet());
                if (setting < entries.size()) {
                    var entry = entries.get(setting);
                    addTextField(x + 18, controlY, w - 36, entry.getValue(),
                        reason -> KickListManager.add(entry.getKey(), reason), 256);
                }
            }
            case 6 -> {
                if (setting == 0) addTextField(x + 18, controlY, w - 36, blockSound.soundId,
                    v -> blockSound.soundId = v, 256);
                else if (setting == 1) addRenderableWidget(new IntSlider(controlX, controlY, controlW, 13,
                    0, 200, blockSound.volumePercent, v -> blockSound.volumePercent = v, "%"));
                else addRenderableWidget(new IntSlider(controlX, controlY, controlW, 13,
                    50, 200, blockSound.pitchPercent, v -> blockSound.pitchPercent = v, "%"));
            }
            case 9 -> {
                StormConfig cfg = StormConfig.get();
                if (setting == 0) addRenderableWidget(new FlatButton(controlX, controlY, controlW, 13,
                    "Edit", () -> { saveAll(); minecraft.gui.setScreen(new PeterUtilsHudScreen()); }));
                else if (setting == 1) addRenderableWidget(new SmallToggle(x + w - 40, controlY, 30, 13,
                    cfg.transparentBackground, v -> { cfg.transparentBackground = v; cfg.save(); }));
                else if (setting == 2) addRenderableWidget(new SmallToggle(x + w - 40, controlY, 30, 13,
                    cfg.hideLabel, v -> { cfg.hideLabel = v; cfg.save(); }));
                else if (setting == 4) addRenderableWidget(new SmallToggle(x + w - 40, controlY, 30, 13,
                    cfg.centerScreen, v -> { cfg.centerScreen = v; cfg.save(); }));
                else addRenderableWidget(new FlatButton(controlX, controlY, controlW, 13,
                    String.format("#%06X", cfg.textRgb & 0xFFFFFF), () -> minecraft.gui.setScreen(
                        new CpsColorPickerScreen(this, "Storm Text Color", () -> cfg.textRgb,
                            rgb -> cfg.textRgb = rgb, cfg::save))));
            }
            case 8 -> addRenderableWidget(new SmallToggle(x + w - 40, controlY, 30, 13,
                ChatConfig.get().shiftClickCopy, v -> {
                    ChatConfig.get().shiftClickCopy = v;
                    ChatConfig.get().save();
                }));
            case 7 -> {
                TerminalTimesConfig cfg = TerminalTimesConfig.get();
                if (setting == 0) addRenderableWidget(new SmallToggle(controlX + controlW - 30, controlY, 30, 13,
                    cfg.terminalTimes, v -> { cfg.terminalTimes = v; cfg.save(); }));
                else if (setting == 1) addRenderableWidget(new SmallToggle(controlX + controlW - 30, controlY, 30, 13,
                    cfg.terminalSplits, v -> { cfg.terminalSplits = v; cfg.save(); }));
                else if (setting == 2) addRenderableWidget(new SmallToggle(controlX + controlW - 30, controlY, 30, 13,
                    cfg.otherPlayers, v -> { cfg.otherPlayers = v; cfg.save(); }));
                else addRenderableWidget(new FlatButton(controlX, controlY, controlW, 13,
                    "Reset", TerminalTimes::resetPbs));
            }
        }
    }

    private void addKeybind(int x, int y, int w, int key, IntConsumer save) {
        addRenderableWidget(new KeybindButton(x, y, w, 13, key, save));
    }

    private void addTextField(int x, int y, int w, String value, Consumer<String> save, int maxLength) {
        EditBox box = new EditBox(font, x, y, w, 13, Component.empty());
        box.setValue(value == null ? "" : value);
        box.setMaxLength(maxLength);
        box.setBordered(false);
        box.setResponder(save);
        addRenderableWidget(box);
    }

    private void addAutoSsField(int x, int y, int w, String value, Consumer<String> save,
                                int maxLength, String hint, boolean numeric) {
        EditBox box = new EditBox(font, x + 3, y + 2, w - 6, 10, Component.literal(numeric ? "Delay in milliseconds" : "Auto Start delays")) {
            @Override public void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
                g.fill(getX() - 3, getY() - 2, getRight() + 3, getBottom() + 1, 0xFF15151A);
                g.fill(getX() - 3, getBottom(), getRight() + 3, getBottom() + 1,
                    isFocused() ? ENABLED_HOVER : 0xFF3B3B46);
                super.extractWidgetRenderState(g, mouseX, mouseY, delta);
            }
        };
        box.setBordered(false);
        box.setMaxLength(maxLength);
        box.setValue(value == null ? "" : value);
        box.setHint(Component.literal(hint));
        box.setResponder(save);
        addRenderableWidget(box);
    }

    private void addClassCycle(int x, int y, int w, String phase) {
        DungeonClass current = leap.phaseRoleMap.getOrDefault(phase, DungeonClass.BERSERK);
        addDropdown(x, y, w, current.toString(), Arrays.stream(DungeonClass.SELECTABLE).map(Object::toString).toList(),
            index -> leap.phaseRoleMap.put(phase, DungeonClass.SELECTABLE[index]));
    }

    private void addDropdown(int x, int y, int w, String selected, List<String> options, IntConsumer select) {
        addRenderableWidget(new FlatButton(x, y, w, 13, selected, () -> {
            dropdownOptions = options;
            dropdownSelect = select;
            dropdownW = Math.max(w, options.stream().mapToInt(font::width).max().orElse(w) + 12);
            dropdownX = Math.max(0, Math.min(x, width - dropdownW));
            dropdownY = Math.max(0, Math.min(y + ROW_H, height - options.size() * ROW_H - 4));
        }));
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, SHADE);
        g.centeredText(font, "PeterUtils", width / 2, 8, TEXT);
        g.centeredText(font, "Configuration", width / 2, 19, DIM);
        CategoryBox firstTab = categoryBoxes.get(0);
        int sidebarX = firstTab.x;
        int sidebarW = firstTab.w;
        g.fill(sidebarX - 1, layoutTop - 1, sidebarX + sidebarW + 1, layoutBottom + 1, BORDER);
        g.fill(sidebarX, layoutTop, sidebarX + sidebarW, layoutBottom, SURFACE);
        for (int category = 0; category < categoryBoxes.size(); category++) {
            CategoryBox box = categoryBoxes.get(category);
            boolean selected = category == selectedCategory;
            boolean hovered = mouseX >= box.x && mouseX < box.x + box.w
                && mouseY >= box.y && mouseY < box.y + ROW_H;
            g.fill(box.x + 4, box.y, box.x + box.w - 4, box.y + ROW_H,
                selected ? HEADER : hovered ? HOVER : SURFACE);
            if (selected) g.fill(box.x + 4, box.y + 4, box.x + 6, box.y + ROW_H - 4,
                0xFF000000 | (GuiStyleConfig.get().accentRgb & 0xFFFFFF));
            g.text(font, CATEGORY_NAMES[category], box.x + 12, box.y + 6, selected ? TEXT : MUTED, false);
        }
        g.fill(contentX - 1, layoutTop - 1, contentX + contentW + 1, layoutBottom + 1, BORDER);
        g.fill(contentX, layoutTop, contentX + contentW, layoutBottom, SURFACE);
        g.fill(contentX, layoutTop, contentX + contentW, layoutTop + HEADER_H, HEADER);
        g.text(font, CATEGORY_NAMES[selectedCategory] + " settings", contentX + 10, layoutTop + 8, TEXT, false);
        for (ModuleHitbox hitbox : moduleHitboxes) {
            if (!visibleRow(hitbox.y, hitbox.category)) continue;
            boolean hover = hitbox.contains(mouseX, mouseY);
            boolean enabled = moduleEnabled(hitbox.module);
            g.fill(hitbox.x + 6, hitbox.y + 2, hitbox.x + hitbox.w - 6, hitbox.y + ROW_H - 2,
                hover ? HOVER : MODULE);
            String visibleName = font.plainSubstrByWidth(MODULE_NAMES[hitbox.module], Math.max(20, hitbox.w - 32));
            if (enabled) {
                g.text(font, Component.literal(visibleName).withStyle(style -> style.withBold(true)
                    .withColor(GuiStyleConfig.get().enabledTextRgb & 0xFFFFFF)), hitbox.x + 16, hitbox.y + 8, TEXT, false);
            } else {
                g.text(font, visibleName, hitbox.x + 16, hitbox.y + 8, hitbox.module == 21 ? TEXT : MUTED, false);
            }
        }
        for (SettingLabel label : settingLabels) {
            int contentTop = layoutTop + HEADER_H;
            int top = Math.max(contentTop, label.y);
            int bottom = Math.min(layoutBottom, label.y + label.h);
            if (top >= bottom) continue;
            g.fill(label.x + 12, top, label.x + label.w - 12, bottom, SETTING);
            g.fill(label.x + 12, top, label.x + 14, bottom,
                0xFF000000 | (GuiStyleConfig.get().accentRgb & 0xFFFFFF));
            g.fill(label.x + 22, bottom - 1, label.x + label.w - 22, bottom, 0xFF292C38);
            if (label.y >= contentTop && label.y + ROW_H <= layoutBottom) {
                g.text(font, font.plainSubstrByWidth(label.text, label.w - 36), label.x + 22, label.y + 8, MUTED, false);
            }
        }
        super.extractRenderState(g, mouseX, mouseY, delta);
        if (!dropdownOptions.isEmpty()) {
            g.fill(dropdownX - 1, dropdownY - 1, dropdownX + dropdownW + 1,
                dropdownY + dropdownOptions.size() * ROW_H + 1, 0xFF50505C);
            for (int i = 0; i < dropdownOptions.size(); i++) {
                int y = dropdownY + i * ROW_H;
                boolean hover = mouseX >= dropdownX && mouseX < dropdownX + dropdownW && mouseY >= y && mouseY < y + ROW_H;
                g.fill(dropdownX, y, dropdownX + dropdownW, y + ROW_H, hover ? ENABLED : 0xFF222228);
                g.text(font, dropdownOptions.get(i), dropdownX + 5, y + 3, TEXT, false);
            }
        }
        g.centeredText(font, "Left click: toggle  |  Right click: settings  |  Scroll: navigate  |  Esc: save",
            width / 2, height - 16, DIM);
    }

    private boolean visibleRow(int y, int category) {
        return category == selectedCategory && y >= layoutTop + HEADER_H && y + ROW_H <= layoutBottom;
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!dropdownOptions.isEmpty()) {
            int index = (int) ((event.y() - dropdownY) / ROW_H);
            if (event.button() == 0 && event.x() >= dropdownX && event.x() < dropdownX + dropdownW
                && event.y() >= dropdownY && index < dropdownOptions.size()) {
                dropdownSelect.accept(index);
                saveAll();
                rebuildGui();
            } else dropdownOptions = List.of();
            return true;
        }
        int button = event.buttonInfo().button();
        if (button == 0) {
            for (int category = 0; category < categoryBoxes.size(); category++) {
                CategoryBox box = categoryBoxes.get(category);
                if (event.x() >= box.x && event.x() < box.x + box.w
                    && event.y() >= box.y && event.y() < box.y + ROW_H) {
                    selectedCategory = category;
                    rebuildGui();
                    return true;
                }
            }
        }
        for (ModuleHitbox hitbox : moduleHitboxes) {
            if (!visibleRow(hitbox.y, hitbox.category) || !hitbox.contains(event.x(), event.y())) continue;
            if (button == 0) {
                if (hitbox.module == 21 || hitbox.module == 5) expanded[hitbox.module] = !expanded[hitbox.module];
                else toggleModule(hitbox.module);
                rebuildGui();
                return true;
            }
            if (button == 1) {
                if (settingNames(hitbox.module).length > 0) {
                    expanded[hitbox.module] = !expanded[hitbox.module];
                }
                rebuildGui();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX >= contentX && mouseX < contentX + contentW && scrollY != 0
            && categoryMaxScroll[selectedCategory] > 0) {
            categoryScroll[selectedCategory] = Math.max(0, Math.min(categoryMaxScroll[selectedCategory],
                categoryScroll[selectedCategory] - (int) Math.signum(scrollY) * ROW_H));
            rebuildGui();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private boolean moduleEnabled(int module) {
        return switch (module) {
            case 20 -> com.peter.peterutils.dungeons.relic.RelicConfig.get().timerEnabled;
            case 19 -> com.peter.peterutils.dungeons.secrettimers.SecretTimersConfig.get().enabled;
            case 18 -> com.peter.peterutils.general.commandkeybind.CommandKeybindConfig.get().enabled;
            case 16 -> com.peter.peterutils.general.slotlocking.SlotLockingConfig.get().bindSlot;
            case 17 -> com.peter.peterutils.general.slotlocking.SlotLockingConfig.get().lockItem;
            case 14 -> com.peter.peterutils.dungeons.relic.RelicConfig.get().auraEnabled;
            case 15 -> com.peter.peterutils.dungeons.relic.RelicConfig.get().triggerbotEnabled;
            case 12 -> com.peter.peterutils.f7.lightshelper.LightsHelperConfig.get().enabled;
            case 13 -> com.peter.peterutils.dungeons.invincibility.InvincibilityConfig.get().enabled;
            case 0 -> click.enabled;
            case 11 -> counter.enabled;
            case 1 -> hide.tooltipHidden;
            case 2 -> ss.enabled;
            case 3 -> m4.enabled;
            case 4 -> leap.enabled;
            case 6 -> blockSound.enabled;
            case 7 -> TerminalTimesConfig.get().enabled;
            case 8 -> ChatConfig.get().enabled;
            case 9 -> StormConfig.get().enabled;
            case 10 -> com.peter.peterutils.f7.termreminder.TermReminderConfig.get().enabled;
            default -> false;
        };
    }

    private void toggleModule(int module) {
        switch (module) {
            case 20 -> {
                var cfg = com.peter.peterutils.dungeons.relic.RelicConfig.get();
                cfg.timerEnabled = !cfg.timerEnabled; cfg.save();
            }
            case 19 -> com.peter.peterutils.dungeons.secrettimers.SecretTimers.setEnabled(
                !com.peter.peterutils.dungeons.secrettimers.SecretTimersConfig.get().enabled);
            case 18 -> {
                var cfg = com.peter.peterutils.general.commandkeybind.CommandKeybindConfig.get();
                cfg.enabled = !cfg.enabled; cfg.save();
            }
            case 16 -> {
                var cfg = com.peter.peterutils.general.slotlocking.SlotLockingConfig.get();
                cfg.bindSlot = !cfg.bindSlot; cfg.save();
            }
            case 17 -> {
                var cfg = com.peter.peterutils.general.slotlocking.SlotLockingConfig.get();
                cfg.lockItem = !cfg.lockItem; cfg.save();
            }
            case 14 -> {
                var cfg = com.peter.peterutils.dungeons.relic.RelicConfig.get();
                cfg.auraEnabled = !cfg.auraEnabled;
                cfg.save();
            }
            case 15 -> {
                var cfg = com.peter.peterutils.dungeons.relic.RelicConfig.get();
                cfg.triggerbotEnabled = !cfg.triggerbotEnabled;
                cfg.save();
            }
            case 12 -> {
                var cfg = com.peter.peterutils.f7.lightshelper.LightsHelperConfig.get();
                cfg.enabled = !cfg.enabled;
                cfg.save();
            }
            case 13 -> {
                var cfg = com.peter.peterutils.dungeons.invincibility.InvincibilityConfig.get();
                cfg.enabled = !cfg.enabled;
                cfg.save();
            }
            case 0 -> click.enabled = !click.enabled;
            case 11 -> counter.enabled = !counter.enabled;
            case 1 -> hide.tooltipHidden = !hide.tooltipHidden;
            case 2 -> ss.enabled = !ss.enabled;
            case 3 -> m4.enabled = !m4.enabled;
            case 4 -> leap.enabled = !leap.enabled;
            case 6 -> blockSound.enabled = !blockSound.enabled;
            case 7 -> TerminalTimes.setEnabled(!TerminalTimesConfig.get().enabled);
            case 8 -> { ChatConfig.get().enabled = !ChatConfig.get().enabled; ChatConfig.get().save(); }
            case 9 -> { StormConfig.get().enabled = !StormConfig.get().enabled; StormConfig.get().save(); }
            case 10 -> {
                var cfg = com.peter.peterutils.f7.termreminder.TermReminderConfig.get();
                cfg.enabled = !cfg.enabled;
                cfg.save();
            }
        }
        saveAll();
    }

    @Override public boolean keyPressed(KeyEvent event) {
        if (!dropdownOptions.isEmpty() && event.key() == InputConstants.KEY_ESCAPE) {
            dropdownOptions = List.of();
            return true;
        }
        if (rebinding != null) {
            rebinding.bind(event.key());
            rebinding = null;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override public void onClose() { saveAll(); minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
    private void saveAll() { counter.save(); m4.save(); hide.save(); ss.save(); click.save(); leap.save(); blockSound.save(); }

    private String[] settingNames(int module) {
        return switch (module) {
            case 21 -> new String[]{"Settings accent", "Enabled module text"};
            case 20 -> new String[]{"Position / Size", "Transparent BG", "Color"};
            case 19 -> new String[]{"Live Title", "Timing Mode", "Position / Size", "Color"};
            case 18 -> new String[0];
            case 14 -> new String[]{"Range", "Click Delay"};
            case 15 -> new String[]{"Click Delay"};
            case 12 -> new String[]{"Highlight", "Color", "Custom Sound", "Mute Vanilla", "Sound ID", "Volume", "Pitch", "Preview"};
            case 13 -> new String[]{"Spirit Mask", "Bonzo Mask", "Phoenix Pet", "Show Ready", "Proc Title"};
            case 0 -> new String[]{"Mode", "Min CPS", "Max CPS", "Keybind"};
            case 11 -> new String[]{"Style", "BG Trans.", "Color"};
            case 1 -> new String[]{"Keybind"};
            case 16 -> new String[]{"Keybind", "Display"};
            case 17 -> new String[]{"Keybind", "Hotbar Stars", "Star Color"};
            case 2 -> new String[]{"Delay (ms)", "Start Clicks", "Start Delay", "No Swing", "Rotations", "No Rotate",
                "Others See Turn", "Turn Speed", "SS Skip", "Block Wrong", "Auto Start"};
            case 3 -> new String[]{"Keybind"};
            case 4 -> new String[]{"Clear", "Maxor", "Storm", "Goldor", "Necron", "Dragons", "Chat Message"};
            case 5 -> KickListManager.getAll().isEmpty() ? new String[]{"No players"}
                : KickListManager.getAll().keySet().toArray(String[]::new);
            case 7 -> new String[]{"Solve time", "Splits", "Players", "Reset PBs"};
            case 8 -> new String[]{"Copy Chat"};
            case 10 -> new String[]{"Position", "Color", "Center"};
            case 9 -> new String[]{"Position", "Clear BG", "Hide Label", "Color", "Center"};
            default -> new String[]{"Sound ID", "Volume", "Pitch"};
        };
    }

    private record CategoryBox(int x, int y, int w) { }
    private record SettingLabel(int x, int y, int w, int h, int category, String text) { }
    private record ModuleHitbox(int module, int category, int x, int y, int w) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + ROW_H;
        }
    }

    private class FlatButton extends AbstractButton {
        private final Runnable press;
        FlatButton(int x, int y, int w, int h, String text, Runnable press) {
            super(x, y, w, h, Component.literal(text));
            this.press = press;
        }
        @Override public void onPress(InputWithModifiers input) { press.run(); }
        @Override protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            String label = getMessage().getString();
            g.fill(getX(), getY(), getRight(), getBottom(), isHovered() || isFocused() ? HOVER : 0xFF252936);
            g.outline(getX(), getY(), getWidth(), getHeight(), isHovered() || isFocused() ? 0xFF6B7285 : 0xFF353A48);
            if (label.matches("#[0-9A-Fa-f]{6}")) {
                int left = getRight() - 20;
                g.text(font, label, getX() + 5, getY() + 3, MUTED, false);
                g.fill(left, getY() + 3, getRight() - 3, getBottom() - 3,
                    0xFF000000 | Integer.parseInt(label.substring(1), 16));
            } else {
                String visible = font.plainSubstrByWidth(label, getWidth() - 8);
                g.centeredText(font, visible, getX() + getWidth() / 2, getY() + 3, TEXT);
            }
        }
        @Override protected void updateWidgetNarration(NarrationElementOutput output) { defaultButtonNarrationText(output); }
    }

    private class SmallToggle extends AbstractButton {
        private boolean value;
        private final Consumer<Boolean> save;
        SmallToggle(int x, int y, int w, int h, boolean value, Consumer<Boolean> save) {
            super(x, y, w, h, Component.empty());
            this.value = value;
            this.save = save;
        }
        @Override public void onPress(InputWithModifiers input) { value = !value; save.accept(value); }
        @Override protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            int left = getRight() - 28;
            int top = getY() + 1;
            int track = value ? 0xFF3EA861 : 0xFF3E4350;
            if (isHovered() || isFocused()) track = value ? 0xFF54C978 : 0xFF555C6C;
            g.fill(left, top, left + 26, top + 11, track);
            int knobX = value ? left + 16 : left + 2;
            g.fill(knobX, top + 2, knobX + 8, top + 9, 0xFFF4F5F8);
        }
        @Override protected void updateWidgetNarration(NarrationElementOutput output) { defaultButtonNarrationText(output); }
    }

    private class KeybindButton extends AbstractButton {
        private int key;
        private final IntConsumer save;
        KeybindButton(int x, int y, int w, int h, int key, IntConsumer save) {
            super(x, y, w, h, Component.empty());
            this.key = key;
            this.save = save;
        }
        @Override public void onPress(InputWithModifiers input) { rebinding = this; }
        void bind(int newKey) { key = newKey; save.accept(newKey); }
        @Override protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            g.fill(getX(), getY(), getRight(), getBottom(), rebinding == this ? ENABLED : (isHovered() ? HOVER : MODULE));
            String label = rebinding == this ? "Press key" : keyName(key);
            g.centeredText(font, label, getX() + getWidth() / 2, getY() + 3, TEXT);
        }
        private String keyName(int keyCode) {
            if (keyCode == -1) return "Unbound";
            return InputConstants.getKey(new KeyEvent(keyCode, 0, 0)).getDisplayName().getString();
        }
        @Override protected void updateWidgetNarration(NarrationElementOutput output) { defaultButtonNarrationText(output); }
    }

    private class IntSlider extends AbstractSliderButton {
        private final int min, max;
        private final IntConsumer save;
        private final String suffix;
        IntSlider(int x, int y, int w, int h, int min, int max, int current, IntConsumer save, String suffix) {
            super(x, y, w, h, Component.empty(), (current - min) / (double) (max - min));
            this.min = min;
            this.max = max;
            this.save = save;
            this.suffix = suffix;
            updateMessage();
        }
        private int current() { return min + (int) Math.round(value * (max - min)); }
        @Override protected void updateMessage() { setMessage(Component.literal(current() + suffix)); }
        @Override protected void applyValue() { save.accept(current()); updateMessage(); }
        @Override public void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            String label = getMessage().getString();
            g.text(font, label, getRight() - font.width(label), getY(), TEXT, false);
            int left = getX() + 4;
            int right = getRight() - 4;
            int knob = left + (int) Math.round(value * (right - left));
            int trackY = getBottom() - 2;
            g.fill(left, trackY, right, trackY + 1, 0xFF50505C);
            g.fill(left, trackY, knob, trackY + 1, ENABLED);
            g.fill(knob - 1, trackY - 1, knob + 2, trackY + 2, isHovered() || isFocused() ? TEXT : ENABLED_HOVER);
        }
    }
}


