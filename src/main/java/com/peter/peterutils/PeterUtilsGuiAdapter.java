package com.peter.peterutils;

import com.peter.peterutils.f7.dragons.DragonTimerConfig;

import com.peter.peterutils.general.autoclicker.AutoclickerConfig;
import com.peter.peterutils.general.chat.ChatConfig;
import com.peter.peterutils.f7.storm.StormConfig;
import com.peter.peterutils.general.cosmetics.CosmeticsConfig;
import com.peter.peterutils.general.cosmetics.MineconCape;
import com.peter.peterutils.general.cosmetics.NickHider;
import com.peter.peterutils.general.freelook.FreelookConfig;
import com.peter.peterutils.f7.autoss.AutoSSConfig;
import com.peter.peterutils.general.blockbreaksound.BlockBreakSoundConfig;
import com.peter.peterutils.dungeons.fastleap.DungeonClass;
import com.peter.peterutils.dungeons.fastleap.FastLeapConfig;
import com.peter.peterutils.general.hidetooltip.HideTooltipConfig;
import com.peter.peterutils.dungeons.m4macro.M4MacroConfig;
import com.peter.peterutils.general.partykick.KickListManager;
import com.peter.peterutils.general.partykick.PartyJoinKicker;
import com.peter.peterutils.general.partykick.PartyKickConfig;
import com.peter.peterutils.f7.terminaltimes.TerminalTimes;
import com.peter.peterutils.f7.terminaltimes.TerminalTimesConfig;
import com.carnage.modernui.core.Branding;
import com.carnage.modernui.core.ClientGuiAdapter;
import com.carnage.modernui.core.GlyphIconProvider;
import com.carnage.modernui.core.GuiModule;
import com.carnage.modernui.core.GuiPreferences;
import com.carnage.modernui.core.GuiSetting;
import com.carnage.modernui.core.IconProvider;
import com.carnage.modernui.input.KeyNames;
import com.carnage.modernui.themes.Theme;
import com.carnage.modernui.themes.ThemeCatalog;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

final class PeterUtilsGuiAdapter implements ClientGuiAdapter {
    private static final int[][] CATEGORY_MODULES = {{0, 6, 8, 16, 17, 18, 27}, {3, 4, 5, 13, 14, 15, 19, 20}, {2, 7, 9, 22, 10, 12, 26}, {}, {1, 25}, {21}, {11, 23, 24}};
    private static final String[] CATEGORY_NAMES = {"General", "Dungeon", "Floor 7", "Slayer", "Render", "GUI Style", "Cosmetics"};
    private static final String[] MODULE_NAMES = {
        "Autoclicker", "Hide Tooltip", "AutoSS", "M4 Macro", "FastLeap", "Party Kick",
        "Block Break Sound", "Terminal Times", "Chat", "Storm Timer", "Term Reminder", "CPS Counter", "Lights Helper",
        "Invincibility Timers", "Relic Aura", "Relic Triggerbot", "Bind Slot", "Lock Item", "Chat Macros",
        "Secret Timers", "Relic Timer", "GUI Style", "Storm Alerts", "Capes", "Nick Hider", "Freelook", "M7 Dragons", "Etherwarp Helper"
    };

    private static final String[] DESCRIPTIONS = {
        "Clicks automatically at a set rate.",
        "Hides item tooltips with a hotkey.",
        "Repeats the Floor 7 Simon Says sequence.",
        "Runs the M4 macro with a hotkey.",
        "Quick-leaps to teammates by dungeon role.",
        "Checks joining players against your kick list.",
        "Replaces the block-break sound.",
        "Tracks Floor 7 terminal solve times and splits.",
        "Controls chat copying and the typing cursor.",
        "Shows elapsed time during the Storm fight.",
        "Reminds you to swap from Duplex to Soul Eater.",
        "Shows your clicks per second.",
        "Highlights Lights puzzle targets and plays cues.",
        "Tracks cheat-death cooldowns.",
        "Auto-interacts with nearby relics.",
        "Auto-interacts with relics under your crosshair.",
        "Links an inventory slot to a hotbar slot.",
        "Protects marked items from inventory actions.",
        "Runs chat commands from keybinds.",
        "Times secret collection in dungeon rooms.",
        "Shows the M7 relic spawn countdown.",
        "Customizes accent and enabled-module colors.",
        "Shows when Storm is crushed or dies.",
        "Displays your selected Minecraft cape locally.",
        "Replaces your visible name with a nickname.",
        "Hold a key to look around without turning.",
        "Shows M7 dragon spawn timers and health.",
        "Replaces Instant Transmission with your chosen sound."
    };
    private static final List<Theme> THEMES = ThemeCatalog.defaults().stream()
        .map(theme -> theme.name.equals("Carnage Default") ? theme.withName("Classic") : theme)
        .toList();
    private static final Branding BRANDING = new Branding("PeterUtils", "PeterUtils",
        FabricLoader.getInstance().getModContainer("peterutils").orElseThrow()
            .getMetadata().getVersion().getFriendlyString(),
        "Dungeon and general utilities", "PU", "peterutils:icon.png");

    private final M4MacroConfig m4 = M4MacroConfig.get();
    private final HideTooltipConfig hide = HideTooltipConfig.get();
    private final AutoSSConfig ss = AutoSSConfig.get();
    private final AutoclickerConfig click = AutoclickerConfig.get();
    private final com.peter.peterutils.general.autoclicker.CpsCounterConfig counter = com.peter.peterutils.general.autoclicker.CpsCounterConfig.get();
    private final BlockBreakSoundConfig blockSound = BlockBreakSoundConfig.get();
    private final FastLeapConfig leap = PeterUtilsClient.getFastLeapConfig();

    private final Screen screen;
    private final GuiStyleConfig style = GuiStyleConfig.get();
    private final GuiPreferences preferences = new GuiPreferences() {
        @Override public String get(String key, String fallback) {
            String value = switch (key) {
                case "category" -> style.category;
                case "theme" -> style.theme;
                default -> null;
            };
            return value == null ? fallback : value;
        }

        @Override public void put(String key, String value) {
            switch (key) {
                case "category" -> style.category = value;
                case "theme" -> style.theme = value;
            }
            save();
        }

        @Override public void save() { style.save(); }
    };

    PeterUtilsGuiAdapter(Screen screen) { this.screen = screen; }

    @Override public Branding branding() { return BRANDING; }
    @Override public List<String> categories() { return List.of(CATEGORY_NAMES); }
    @Override public GuiPreferences preferences() { return preferences; }
    @Override public List<Theme> themes() { return THEMES; }
    @Override public Theme defaultTheme() { return ThemeCatalog.defaultTheme(); }
    @Override public Theme currentTheme() {
        Theme theme = ThemeCatalog.byName(THEMES, style.theme, defaultTheme());
        if (style.customAccent == null ? style.accentRgb != GuiStyleConfig.DEFAULT_ACCENT : style.customAccent) {
            int accent = 0xFF000000 | (style.accentRgb & 0xFFFFFF);
            return theme.withAccent(accent, accent);
        }
        return theme;
    }
    @Override public void applyTheme(Theme theme) {
        style.customAccent = false;
        preferences.put("theme", theme.name);
    }
    @Override public void save() { saveAll(); }
    @Override public KeyNames keyNames() {
        return key -> InputConstants.getKey(new KeyEvent(key, 0, 0))
            .getDisplayName().getString();
    }
    @Override public int moduleNameColor(GuiModule module, Theme theme) {
        return module.isEnabled() ? 0xFF000000 | (style.enabledTextRgb & 0xFFFFFF) : theme.text;
    }
    @Override public IconProvider iconProvider() { return GlyphIconProvider.INSTANCE; }

    @Override public List<GuiModule> modules() {
        var modules = new ArrayList<GuiModule>();
        for (int category = 0; category < CATEGORY_NAMES.length; category++) {
            for (int index : CATEGORY_MODULES[category]) {
                String name = MODULE_NAMES[index];
                boolean configurableOnly = index == 21;
                GuiModule card = new GuiModule(id(name), name, DESCRIPTIONS[index], CATEGORY_NAMES[category],
                    false, () -> moduleEnabled(index), configurableOnly ? null : value -> setModuleEnabled(index, value));
                if (index == 0) {
                    com.peter.peterutils.general.autoclicker.AutoclickerSettings.addTo(card, click);
                } else {
                    String[] names = settingNames(index);
                    for (int setting = 0; setting < names.length; setting++) {
                        addSetting(card, index, setting, names[setting]);
                    }
                }
                modules.add(card);
            }
        }
        modules.add(
            com.peter.peterutils.dungeons.warpcooldown.WarpCooldown.module(screen)
        );
        var starMobs = new GuiModule("star-mob-esp", "Star Mob ESP",
            "Highlights starred dungeon mobs through walls without glowing.", "Render", false,
            () -> com.peter.peterutils.dungeons.starmob.StarMobConfig.get().enabled,
            com.peter.peterutils.dungeons.starmob.StarMobEsp::setEnabled);
        var starConfig = com.peter.peterutils.dungeons.starmob.StarMobConfig.get();
        mode(starMobs, "Style", () -> starConfig.style, List.of("Outline", "Filled", "Both"),
            value -> { starConfig.style = List.of("Outline", "Filled", "Both").get(value); starConfig.save(); });
        number(starMobs, "Outline width", 1, 6, () -> starConfig.lineWidth,
            value -> { starConfig.lineWidth = value; starConfig.save(); }, "");
        number(starMobs, "Fill opacity", 5, 100, () -> starConfig.fillOpacity,
            value -> { starConfig.fillOpacity = value; starConfig.save(); }, "%");
        toggle(starMobs, "Hide invisible mobs", () -> starConfig.hideInvisible,
            value -> { starConfig.hideInvisible = value; starConfig.save(); });
        toggle(starMobs, "Outline contrast", () -> starConfig.outlineContrast,
            value -> { starConfig.outlineContrast = value; starConfig.save(); });
        color(starMobs, "Starred mobs", "Starred Mob Color", () -> starConfig.starRgb,
            value -> starConfig.starRgb = value, starConfig::save);
        color(starMobs, "Tank mobs", "Tank Mob Color", () -> starConfig.tankRgb,
            value -> starConfig.tankRgb = value, starConfig::save);
        color(starMobs, "Minibosses", "Miniboss Color", () -> starConfig.miniRgb,
            value -> starConfig.miniRgb = value, starConfig::save);
        color(starMobs, "Fels", "Fel Color", () -> starConfig.felRgb,
            value -> starConfig.felRgb = value, starConfig::save);
        modules.add(starMobs);
        var highlights = new GuiModule("room-highlights", "Room Highlights",
            "Saves block highlights per dungeon room and boss floor. Use /highlight.", "Render", false,
            () -> com.peter.peterutils.dungeons.highlight.RoomHighlights.settings().enabled,
            value -> com.peter.peterutils.dungeons.highlight.RoomHighlights.configure(cfg -> cfg.enabled = value));
        action(highlights, "Toggle targeted block", com.peter.peterutils.dungeons.highlight.RoomHighlights::toggleTarget);
        toggle(highlights, "Edit mode", com.peter.peterutils.dungeons.highlight.RoomHighlights::editing,
            com.peter.peterutils.dungeons.highlight.RoomHighlights::setEditing);
        color(highlights, "New highlight color", "New Highlight Color",
            () -> com.peter.peterutils.dungeons.highlight.RoomHighlights.settings().colorRgb,
            value -> com.peter.peterutils.dungeons.highlight.RoomHighlights.settings().colorRgb = value,
            () -> com.peter.peterutils.dungeons.highlight.RoomHighlights.configure(cfg -> {}));
        number(highlights, "Fill opacity", 0, 100,
            () -> com.peter.peterutils.dungeons.highlight.RoomHighlights.settings().opacity,
            value -> com.peter.peterutils.dungeons.highlight.RoomHighlights.configure(cfg -> cfg.opacity = value), "%");
        toggle(highlights, "New highlights through walls",
            () -> com.peter.peterutils.dungeons.highlight.RoomHighlights.settings().throughWalls,
            value -> com.peter.peterutils.dungeons.highlight.RoomHighlights.configure(cfg -> cfg.throughWalls = value));
        toggle(highlights, "Hide while inside",
            () -> com.peter.peterutils.dungeons.highlight.RoomHighlights.settings().hideInside,
            value -> com.peter.peterutils.dungeons.highlight.RoomHighlights.configure(cfg -> cfg.hideInside = value));
        mode(highlights, "Style",
            () -> com.peter.peterutils.dungeons.highlight.RoomHighlights.settings().style,
            List.of("Outline", "Filled", "Both"), value -> com.peter.peterutils.dungeons.highlight.RoomHighlights.configure(
                cfg -> cfg.style = List.of("Outline", "Filled", "Both").get(value)));
        number(highlights, "Outline width", 1, 6,
            () -> com.peter.peterutils.dungeons.highlight.RoomHighlights.settings().lineWidth,
            value -> com.peter.peterutils.dungeons.highlight.RoomHighlights.configure(cfg -> cfg.lineWidth = value), "");
        action(highlights, "Clear current room", com.peter.peterutils.dungeons.highlight.RoomHighlights::clearRoom);
        modules.add(highlights);
        var dungeonHighlights = new GuiModule("dungeon-highlights", "Dungeon Highlights",
            "Saves outline-only etherwarp waypoints per room. Use /dhighlight.", "Render", false,
            () -> com.peter.peterutils.dungeons.highlight.DungeonHighlights.settings().enabled,
            value -> com.peter.peterutils.dungeons.highlight.DungeonHighlights.configure(cfg -> cfg.enabled = value));
        action(dungeonHighlights, "Toggle targeted block", com.peter.peterutils.dungeons.highlight.DungeonHighlights::toggleTarget);
        toggle(dungeonHighlights, "Edit mode", com.peter.peterutils.dungeons.highlight.DungeonHighlights::editing,
            com.peter.peterutils.dungeons.highlight.DungeonHighlights::setEditing);
        color(dungeonHighlights, "Color", "Dungeon Highlight Color",
            () -> com.peter.peterutils.dungeons.highlight.DungeonHighlights.settings().colorRgb,
            value -> com.peter.peterutils.dungeons.highlight.DungeonHighlights.settings().colorRgb = value,
            () -> com.peter.peterutils.dungeons.highlight.DungeonHighlights.configure(cfg -> {}));
        number(dungeonHighlights, "Outline width", 1, 6,
            () -> com.peter.peterutils.dungeons.highlight.DungeonHighlights.settings().lineWidth,
            value -> com.peter.peterutils.dungeons.highlight.DungeonHighlights.configure(cfg -> cfg.lineWidth = value), "");
        toggle(dungeonHighlights, "New highlights through walls",
            () -> com.peter.peterutils.dungeons.highlight.DungeonHighlights.settings().throughWalls,
            value -> com.peter.peterutils.dungeons.highlight.DungeonHighlights.configure(cfg -> cfg.throughWalls = value));
        toggle(dungeonHighlights, "Hide while inside",
            () -> com.peter.peterutils.dungeons.highlight.DungeonHighlights.settings().hideInside,
            value -> com.peter.peterutils.dungeons.highlight.DungeonHighlights.configure(cfg -> cfg.hideInside = value));
        action(dungeonHighlights, "Clear current room", com.peter.peterutils.dungeons.highlight.DungeonHighlights::clearRoom);
        modules.add(dungeonHighlights);
        modules.add(com.peter.peterutils.dungeons.etherwarpfix.EtherwarpFix.module());
        modules.add(com.peter.peterutils.general.fullbright.Fullbright.module());
        modules.add(com.peter.peterutils.slayer.sven.SvenHelper.module(screen));
        modules.add(com.peter.peterutils.slayer.miniboss.SlayerMinibossEsp.module(screen));
        modules.add(com.peter.peterutils.slayer.bossspawn.SlayerBossSpawned.module(screen));
        modules.add(com.peter.peterutils.slayer.bossspawn.SlayerBossSpawned.minibossModule(screen));
        modules.add(com.peter.peterutils.general.chatalerts.CustomChatAlerts.module(screen));
        modules.add(com.peter.peterutils.general.ragtimer.RagTimer.module(screen));
        return modules;
    }

    private void addSetting(GuiModule card, int module, int setting, String label) {
        switch (module) {
            case 27 -> {
                var cfg = com.peter.peterutils.general.etherwarp.EtherwarpConfig.get();
                if (setting == 0) input(card, label, () -> cfg.soundId, v -> { cfg.soundId = v; cfg.save(); }, 256, false);
                else if (setting == 1) number(card, label, 0, 200, () -> cfg.volumePercent, v -> { cfg.volumePercent = v; cfg.save(); }, "%");
                else if (setting == 2) number(card, label, 50, 200, () -> cfg.pitchPercent, v -> { cfg.pitchPercent = v; cfg.save(); }, "%");
                else action(card, label, com.peter.peterutils.general.etherwarp.EtherwarpHelper::previewSound);
            }
            case 26 -> {
                var cfg = DragonTimerConfig.get();
                if (setting == 0) toggle(card, label, () -> cfg.dragonTimer, enabled -> { cfg.dragonTimer = enabled; cfg.save(); });
                else if (setting == 1) card.add(new GuiSetting.Mode(id(label), label,
                    Arrays.stream(com.peter.peterutils.f7.dragons.DragonTimerStyle.values()).map(value -> value.label).toList(),
                    () -> cfg.timerStyle.label,
                    value -> { cfg.timerStyle = Arrays.stream(com.peter.peterutils.f7.dragons.DragonTimerStyle.values())
                        .filter(style -> style.label.equals(value)).findFirst().orElseThrow(); cfg.save(); })
                    .visibleWhen(() -> cfg.dragonTimer));
                else if (setting == 2) card.add(new GuiSetting.Toggle(id(label), label, () -> cfg.timerSymbol,
                    enabled -> { cfg.timerSymbol = enabled; cfg.save(); }).visibleWhen(() -> cfg.dragonTimer));
                else if (setting == 3) toggle(card, label, () -> cfg.dragonHealth,
                    enabled -> { cfg.dragonHealth = enabled; cfg.save(); });
                else action(card, label, () -> open(new PeterUtilsHudScreen(screen)));
            }
            case 25 -> {
                var cfg = FreelookConfig.get();
                keybind(card, label, () -> cfg.keyCode, value -> { cfg.keyCode = value; cfg.save(); });
            }
            case 24 -> {
                var cfg = CosmeticsConfig.get();
                input(card, label, NickHider::alias, name -> {
                    cfg.nickname = name.isBlank() ? "Player" : name;
                    cfg.save();
                }, 16, false);
            }
            case 23 -> mode(card, label, MineconCape::selectedName, MineconCape.OPTIONS, MineconCape::select);
            case 21 -> {
                var cfg = GuiStyleConfig.get();
                if (setting == 0) color(card, label, "Settings Accent Color", () -> cfg.accentRgb, rgb -> {
                    cfg.accentRgb = rgb;
                    cfg.customAccent = true;
                }, cfg::save);
                else color(card, label, "Enabled Module Text", () -> cfg.enabledTextRgb, rgb -> cfg.enabledTextRgb = rgb, cfg::save);
            }
            case 20 -> {
                var cfg = com.peter.peterutils.dungeons.relic.RelicConfig.get();
                if (setting == 0) action(card, label, () -> open(new PeterUtilsHudScreen(screen)));
                else if (setting == 1) toggle(card, label, () -> cfg.timerTransparentBackground, v -> { cfg.timerTransparentBackground = v; cfg.save(); });
                else if (setting == 2) color(card, label, "Relic Timer Color", () -> cfg.timerTextRgb, rgb -> cfg.timerTextRgb = rgb, cfg::save);
                else if (setting == 3) number(card, label, 1, 200, () -> cfg.spawnTicks, ticks -> { cfg.spawnTicks = ticks; cfg.save(); }, " ticks");
                else toggle(card, label, () -> cfg.showMilliseconds, enabled -> { cfg.showMilliseconds = enabled; cfg.save(); });
            }
            case 19 -> {
                var cfg = com.peter.peterutils.dungeons.secrettimers.SecretTimersConfig.get();
                if (setting == 0) toggle(card, label, () -> cfg.showTitle, v -> { cfg.showTitle = v; cfg.save(); });
                else if (setting == 1) mode(card, label, () -> cfg.timingMode == 1 ? "Room Time" : "Secrets Taken",
                    List.of("Secrets Taken", "Room Time"), v -> { cfg.timingMode = v; cfg.save(); });
                else if (setting == 2) action(card, label, () -> open(new PeterUtilsHudScreen(screen)));
                else color(card, label, "Secret Timer Color", () -> cfg.textRgb, rgb -> cfg.textRgb = rgb, cfg::save);
            }
            case 18 -> {
                action(card, label, () -> open(new MultiChatMacrosScreen(screen)));
            }
            case 16 -> {
                var cfg = com.peter.peterutils.general.slotlocking.SlotLockingConfig.get();
                if (setting == 0) keybind(card, label, () -> cfg.bindSlotKeyCode,
                    v -> { cfg.bindSlotKeyCode = v; cfg.save(); });
                else mode(card, label, () -> List.of("Always On", "Hover Line", "Hover Only").get(Math.max(0, Math.min(2, cfg.bindRenderMode))),
                    List.of("Always On", "Hover Line", "Hover Only"),
                    v -> { cfg.bindRenderMode = v; cfg.save(); });
            }
            case 17 -> {
                var cfg = com.peter.peterutils.general.slotlocking.SlotLockingConfig.get();
                if (setting == 0) keybind(card, label, () -> cfg.lockItemKeyCode,
                    v -> { cfg.lockItemKeyCode = v; cfg.save(); });
                else if (setting == 1) toggle(card, label, () -> cfg.hotbarStars, v -> { cfg.hotbarStars = v; cfg.save(); });
                else color(card, label, "Locked Item Star Color", () -> cfg.starRgb, rgb -> cfg.starRgb = rgb, cfg::save);
            }
            case 14 -> {
                var cfg = com.peter.peterutils.dungeons.relic.RelicConfig.get();
                if (setting == 0) number(card, label, 1, 6, () -> cfg.auraRange, v -> { cfg.auraRange = v; cfg.save(); }, " blocks");
                else number(card, label, 50, 500, () -> cfg.auraDelayMs, v -> { cfg.auraDelayMs = v; cfg.save(); }, "ms");
            }
            case 15 -> {
                var cfg = com.peter.peterutils.dungeons.relic.RelicConfig.get();
                number(card, label, 50, 500, () -> cfg.triggerbotDelayMs, v -> { cfg.triggerbotDelayMs = v; cfg.save(); }, "ms");
            }
            case 12 -> {
                var cfg = com.peter.peterutils.f7.lightshelper.LightsHelperConfig.get();
                if (setting == 0) toggle(card, label, () -> cfg.highlight, v -> { cfg.highlight = v; cfg.save(); });
                else if (setting == 1) color(card, label, "Lights Highlight Color", () -> cfg.highlightRgb, rgb -> cfg.highlightRgb = rgb, cfg::save);
                else if (setting == 2) toggle(card, label, () -> cfg.customSound, v -> { cfg.customSound = v; cfg.save(); });
                else if (setting == 3) toggle(card, label, () -> cfg.muteVanilla, v -> { cfg.muteVanilla = v; cfg.save(); });
                else if (setting == 4) input(card, label, () -> cfg.soundId,
                    v -> { cfg.soundId = v; cfg.save(); }, 256, false);
                else if (setting == 5) number(card, label, 0, 200, () -> cfg.volumePercent, v -> { cfg.volumePercent = v; cfg.save(); }, "%");
                else if (setting == 6) number(card, label, 50, 200, () -> cfg.pitchPercent, v -> { cfg.pitchPercent = v; cfg.save(); }, "%");
                else action(card, label, com.peter.peterutils.f7.lightshelper.LightsHelper::previewSound);
                if (setting >= 3) card.settings.getLast().visibleWhen(() -> cfg.customSound);
            }
            case 13 -> {
                var cfg = com.peter.peterutils.dungeons.invincibility.InvincibilityConfig.get();
                BooleanSupplier value = () -> switch (setting) {
                    case 0 -> cfg.showSpirit;
                    case 1 -> cfg.showBonzo;
                    case 2 -> cfg.showPhoenix;
                    case 3 -> cfg.showReady;
                    default -> cfg.showTitle;
                };
                toggle(card, label, value, v -> {
                    switch (setting) {
                        case 0 -> cfg.showSpirit = v;
                        case 1 -> cfg.showBonzo = v;
                        case 2 -> cfg.showPhoenix = v;
                        case 3 -> cfg.showReady = v;
                        default -> cfg.showTitle = v;
                    }
                    cfg.save();
                });
            }
            case 10 -> {
                var cfg = com.peter.peterutils.f7.termreminder.TermReminderConfig.get();
                if (setting == 0) action(card, label, () -> open(new PeterUtilsHudScreen(screen)));
                else if (setting == 1) color(card, label, "Term Reminder Color", () -> cfg.textRgb, rgb -> cfg.textRgb = rgb, cfg::save);
                else toggle(card, label, () -> cfg.centered, v -> { cfg.centered = v; cfg.save(); });
            }
            case 11 -> {
                if (setting == 0) mode(card, label, () -> counter.cpsCounterStyle.example(),
                    List.of("0 CPS", "0", "CPS: 0"), index -> counter.cpsCounterStyle = AutoclickerConfig.CpsCounterStyle.values()[index + 1]);
                else if (setting == 1) number(card, label, 0, 100, () -> counter.cpsBackgroundTransparency, v -> counter.cpsBackgroundTransparency = v, "%");
                else color(card, label, "CPS Text Color", () -> counter.cpsTextRgb, rgb -> counter.cpsTextRgb = rgb, counter::save);
            }
            case 1 -> keybind(card, label, () -> hide.toggleKeyCode, v -> hide.toggleKeyCode = v);
            case 2 -> {
                if (setting == 0) input(card, label, () -> String.valueOf(ss.delay), v -> {
                    try { ss.delay = Math.max(0, Integer.parseInt(v)); } catch (NumberFormatException ignored) { }
                }, 10, true);
                else if (setting == 1) number(card, label, 1, 10, () -> ss.startClicks, v -> ss.startClicks = v, "");
                else if (setting == 2) number(card, label, 1, 25, () -> ss.startClickDelay, v -> ss.startClickDelay = v, "t");
                else if (setting == 3) toggle(card, label, () -> ss.noSwing, v -> ss.noSwing = v);
                else if (setting == 4) toggle(card, label, () -> ss.rotations, v -> ss.rotations = v);
                else if (setting == 5) toggle(card, label, () -> ss.noRotate, v -> ss.noRotate = v);
                else if (setting == 6) toggle(card, label, () -> ss.showNoRotateToPlayers, v -> ss.showNoRotateToPlayers = v);
                else if (setting == 7) number(card, label, 1, 90, () -> ss.rotationSpeed, v -> ss.rotationSpeed = v, " deg/t");
                else if (setting == 8) toggle(card, label, () -> ss.ssSkip, v -> ss.ssSkip = v);
                else if (setting == 9) toggle(card, label, () -> ss.blockWrongClicks, v -> ss.blockWrongClicks = v);
                else if (setting == 10) toggle(card, label, () -> ss.autoStartOnAim, v -> ss.autoStartOnAim = v);
                else if (setting == 11) number(card, label, 1, 5, () -> ss.minTurnTicks, v -> ss.minTurnTicks = v, " ticks");
                else toggle(card, label, () -> ss.showSolver, v -> { ss.showSolver = v; ss.save(); });
            }
            case 3 -> keybind(card, label, () -> m4.toggleKeyCode, v -> m4.toggleKeyCode = v);
            case 4 -> {
                if (setting < 6) classMode(card, label, "P" + setting);
                else toggle(card, label, () -> leap.showLeapMessage, v -> leap.showLeapMessage = v);
            }
            case 5 -> {
                if (KickListManager.contains(label)) {
                    input(card, label, () -> KickListManager.getReason(label),
                        reason -> {
                            if (!KickListManager.add(label, reason)) {
                                var player = Minecraft.getInstance().player;
                                if (player != null) player.sendSystemMessage(
                                    net.minecraft.network.chat.Component.literal("[PeterUtils] Could not save the kick list."));
                            }
                        }, 256, false);
                }
            }
            case 6 -> {
                if (setting == 0) input(card, label, () -> blockSound.soundId,
                    v -> blockSound.soundId = v, 256, false);
                else if (setting == 1) number(card, label, 0, 200, () -> blockSound.volumePercent, v -> blockSound.volumePercent = v, "%");
                else number(card, label, 50, 200, () -> blockSound.pitchPercent, v -> blockSound.pitchPercent = v, "%");
            }
            case 9 -> {
                StormConfig cfg = StormConfig.get();
                if (setting == 0) action(card, label, () -> open(new PeterUtilsHudScreen(screen)));
                else if (setting == 1) toggle(card, label, () -> cfg.transparentBackground, v -> { cfg.transparentBackground = v; cfg.save(); });
                else if (setting == 2) toggle(card, label, () -> cfg.hideLabel, v -> { cfg.hideLabel = v; cfg.save(); });
                else if (setting == 4) toggle(card, label, () -> cfg.centerScreen, v -> { cfg.centerScreen = v; cfg.save(); });
                else color(card, label, "Storm Timer Color", () -> cfg.textRgb, rgb -> cfg.textRgb = rgb, cfg::save);
            }
            case 22 -> {
                StormConfig cfg = StormConfig.get();
                if (setting == 0) toggle(card, label, () -> cfg.showCrush, v -> { cfg.showCrush = v; cfg.save(); });
                else if (setting == 1) toggle(card, label, () -> cfg.showDeath, v -> { cfg.showDeath = v; cfg.save(); });
                else if (setting == 2) action(card, label, () -> open(new PeterUtilsHudScreen(screen)));
                else if (setting == 3) toggle(card, label, () -> cfg.transparentBackground, v -> { cfg.transparentBackground = v; cfg.save(); });
                else if (setting == 4) toggle(card, label, () -> cfg.alertsCentered, v -> { cfg.alertsCentered = v; cfg.save(); });
                else if (setting == 5) color(card, label, "Storm Crushed Color", () -> cfg.crushTextRgb, rgb -> cfg.crushTextRgb = rgb, cfg::save);
                else color(card, label, "Storm Death Color", () -> cfg.alertsTextRgb, rgb -> cfg.alertsTextRgb = rgb, cfg::save);
            }
            case 8 -> {
                var config = ChatConfig.get();
                if (setting == 0) toggle(card, label, () -> config.shiftClickCopy,
                    value -> { config.shiftClickCopy = value; config.save(); });
                else toggle(card, label, () -> config.showCursor,
                    value -> { config.showCursor = value; config.save(); });
            }
            case 7 -> {
                TerminalTimesConfig cfg = TerminalTimesConfig.get();
                if (setting == 0) toggle(card, label, () -> cfg.terminalTimes, v -> { cfg.terminalTimes = v; cfg.save(); });
                else if (setting == 1) toggle(card, label, () -> cfg.terminalSplits, v -> { cfg.terminalSplits = v; cfg.save(); });
                else if (setting == 2) toggle(card, label, () -> cfg.otherPlayers, v -> { cfg.otherPlayers = v; cfg.save(); });
                else if (setting == 3) toggle(card, label, () -> cfg.showTotalLabel, v -> { cfg.showTotalLabel = v; cfg.save(); });
                else if (setting == 4) color(card, label, "Terminal Times Split Color",
                    () -> cfg.splitColorRgb, rgb -> cfg.splitColorRgb = rgb, cfg::save);
                else action(card, label, TerminalTimes::resetPbs);
            }
        }
    }

    private void open(Screen editor) {
        saveAll();
        MinecraftGuiAccess.setScreen(Minecraft.getInstance(), editor);
    }

    private void saveAll() {
        counter.save();
        m4.save();
        hide.save();
        ss.save();
        click.save();
        leap.save();
        blockSound.save();
    }

    private static String id(String label) {
        return label.toLowerCase(Locale.ROOT).replace(' ', '-');
    }

    private static void toggle(GuiModule card, String label, BooleanSupplier get, Consumer<Boolean> set) {
        card.add(new GuiSetting.Toggle(id(label), label, get, set));
    }

    private static void number(GuiModule card, String label, int min, int max, IntSupplier get, IntConsumer set, String suffix) {
        card.add(new GuiSetting.Number(id(label), label, min, max, true, suffix, get::getAsInt, value -> set.accept((int) value)));
    }

    private static void mode(GuiModule card, String label, Supplier<String> get, List<String> options, IntConsumer set) {
        card.add(new GuiSetting.Mode(id(label), label, options, get, value -> set.accept(options.indexOf(value))));
    }

    private void classMode(GuiModule card, String label, String phase) {
        mode(card, label, () -> leap.phaseRoleMap.getOrDefault(phase, DungeonClass.BERSERK).toString(),
            Arrays.stream(DungeonClass.SELECTABLE).map(Object::toString).toList(),
            index -> leap.phaseRoleMap.put(phase, DungeonClass.SELECTABLE[index]));
    }

    private static void keybind(GuiModule card, String label, IntSupplier get, IntConsumer set) {
        card.add(new GuiSetting.Keybind(id(label), label, () -> get.getAsInt() == -1 ? 0 : get.getAsInt(),
            code -> set.accept(code == 0 ? -1 : code)));
    }

    private static void input(GuiModule card, String label, Supplier<String> get, Consumer<String> set, int length, boolean numeric) {
        card.add(new GuiSetting.Text(id(label), label, numeric, length, get, set));
    }

    private static void action(GuiModule card, String label, Runnable run) {
        card.add(new GuiSetting.Action(id(label), label, run));
    }

    private void color(GuiModule card, String label, String title, IntSupplier get, IntConsumer set, Runnable save) {
        card.add(new GuiSetting.Color(id(label), label, () -> 0xFF000000 | (get.getAsInt() & 0xFFFFFF), argb -> {
            set.accept(argb & 0xFFFFFF);
            save.run();
        }).withPicker(() -> open(new CpsColorPickerScreen(screen, title, get, set, save))));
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
            case 5 -> PartyKickConfig.get().enabled;
            case 6 -> blockSound.enabled;
            case 7 -> TerminalTimesConfig.get().enabled;
            case 8 -> ChatConfig.get().enabled;
            case 9 -> StormConfig.get().enabled;
            case 22 -> StormConfig.get().alertsEnabled;
            case 23 -> CosmeticsConfig.get().mineconCapeEnabled;
            case 24 -> CosmeticsConfig.get().nickHiderEnabled;
            case 25 -> FreelookConfig.get().enabled;
            case 26 -> DragonTimerConfig.get().enabled;
            case 27 -> com.peter.peterutils.general.etherwarp.EtherwarpConfig.get().enabled;
            case 10 -> com.peter.peterutils.f7.termreminder.TermReminderConfig.get().enabled;
            default -> false;
        };
    }

    private void setModuleEnabled(int module, boolean enabled) {
        if (moduleEnabled(module) == enabled) return;
        switch (module) {
            case 20 -> {
                var cfg = com.peter.peterutils.dungeons.relic.RelicConfig.get();
                cfg.timerEnabled = enabled; cfg.save();
            }
            case 19 -> com.peter.peterutils.dungeons.secrettimers.SecretTimers.setEnabled(enabled);
            case 18 -> {
                var cfg = com.peter.peterutils.general.commandkeybind.CommandKeybindConfig.get();
                cfg.enabled = enabled; cfg.save();
            }
            case 16 -> {
                var cfg = com.peter.peterutils.general.slotlocking.SlotLockingConfig.get();
                cfg.bindSlot = enabled; cfg.save();
            }
            case 17 -> {
                var cfg = com.peter.peterutils.general.slotlocking.SlotLockingConfig.get();
                cfg.lockItem = enabled; cfg.save();
            }
            case 14 -> {
                var cfg = com.peter.peterutils.dungeons.relic.RelicConfig.get();
                cfg.auraEnabled = enabled;
                cfg.save();
            }
            case 15 -> {
                var cfg = com.peter.peterutils.dungeons.relic.RelicConfig.get();
                cfg.triggerbotEnabled = enabled;
                cfg.save();
            }
            case 12 -> {
                var cfg = com.peter.peterutils.f7.lightshelper.LightsHelperConfig.get();
                cfg.enabled = enabled;
                cfg.save();
            }
            case 13 -> {
                var cfg = com.peter.peterutils.dungeons.invincibility.InvincibilityConfig.get();
                cfg.enabled = enabled;
                cfg.save();
            }
            case 0 -> click.enabled = enabled;
            case 11 -> counter.enabled = enabled;
            case 1 -> hide.tooltipHidden = enabled;
            case 2 -> ss.enabled = enabled;
            case 3 -> m4.enabled = enabled;
            case 4 -> leap.enabled = enabled;
            case 5 -> PartyJoinKicker.setEnabled(enabled);
            case 6 -> blockSound.enabled = enabled;
            case 7 -> TerminalTimes.setEnabled(enabled);
            case 8 -> { ChatConfig.get().enabled = enabled; ChatConfig.get().save(); }
            case 9 -> { StormConfig.get().enabled = enabled; StormConfig.get().save(); }
            case 22 -> { StormConfig.get().alertsEnabled = enabled; StormConfig.get().save(); }
            case 23 -> { CosmeticsConfig.get().mineconCapeEnabled = enabled; CosmeticsConfig.get().save(); }
            case 24 -> { CosmeticsConfig.get().nickHiderEnabled = enabled; CosmeticsConfig.get().save(); }
            case 25 -> { FreelookConfig.get().enabled = enabled; FreelookConfig.get().save(); }
            case 26 -> { DragonTimerConfig.get().enabled = enabled; DragonTimerConfig.get().save(); }
            case 27 -> {
                var cfg = com.peter.peterutils.general.etherwarp.EtherwarpConfig.get();
                cfg.enabled = enabled;
                cfg.save();
            }
            case 10 -> {
                var cfg = com.peter.peterutils.f7.termreminder.TermReminderConfig.get();
                cfg.enabled = enabled;
                cfg.save();
            }
        }
        saveAll();
    }

    private String[] settingNames(int module) {
        return switch (module) {
            case 21 -> new String[]{"Settings accent", "Enabled module text"};
            case 20 -> new String[]{"Position / Size", "Transparent BG", "Color", "Spawn Delay", "Milliseconds"};
            case 19 -> new String[]{"Live Title", "Timing Mode", "Position / Size", "Color"};
            case 18 -> new String[]{"Open macro editor"};
            case 14 -> new String[]{"Range", "Click Delay"};
            case 15 -> new String[]{"Click Delay"};
            case 12 -> new String[]{"Highlight", "Color", "Custom Sound", "Mute Vanilla", "Sound ID", "Volume", "Pitch", "Preview"};
            case 13 -> new String[]{"Spirit Mask", "Bonzo Mask", "Phoenix Pet", "Show Ready", "Proc Title"};
            case 11 -> new String[]{"Style", "BG Trans.", "Color"};
            case 1 -> new String[]{"Keybind"};
            case 16 -> new String[]{"Keybind", "Display"};
            case 17 -> new String[]{"Keybind", "Hotbar Stars", "Star Color"};
            case 2 -> new String[]{"Delay (ms)", "Start Clicks", "Start Delay", "No Swing", "Rotations", "No Rotate",
                "Others See Turn", "Turn Speed", "SS Skip", "Block Wrong", "Auto Start", "Minimum Turn Ticks", "Show Solver"};
            case 3 -> new String[]{"Keybind"};
            case 4 -> new String[]{"Clear", "Maxor", "Storm", "Goldor", "Necron", "Dragons", "Chat Message"};
            case 5 -> KickListManager.getAll().isEmpty() ? new String[]{"No players on the kick list"}
                : KickListManager.getAll().keySet().toArray(String[]::new);
            case 7 -> new String[]{"Solve time", "Splits", "Players", "Show Total label", "Split Color", "Reset PBs"};
            case 8 -> new String[]{"Copy Chat", "Chat cursor"};
            case 10 -> new String[]{"Position", "Color", "Center"};
            case 9 -> new String[]{"Position", "Clear BG", "Hide Label", "Color", "Center"};
            case 22 -> new String[]{"Storm Crushed", "Storm Died", "Position / Size", "Clear BG", "Center", "Crush Color", "Death Color"};
            case 23 -> new String[]{"Cape"};
            case 24 -> new String[]{"Nickname"};
            case 25 -> new String[]{"Hold key"};
            case 26 -> new String[]{"Dragon Timer", "Timer Style", "Timer Symbol", "Dragon Health", "Position / Size"};
            case 27 -> new String[]{"Sound ID", "Volume", "Pitch", "Preview"};
            default -> new String[]{"Sound ID", "Volume", "Pitch"};
        };
    }

}
