package com.peter.peterutils.general.autoclicker;

import com.carnage.modernui.core.GuiModule;
import com.carnage.modernui.core.GuiSetting;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class AutoclickerSettings {
    private static final List<String> MODIFIERS = List.of("None", "Shift", "Ctrl", "Shift + Ctrl", "Alt", "Shift + Alt", "Ctrl + Alt", "Shift + Ctrl + Alt");
    private AutoclickerSettings() { }

    public static void addTo(GuiModule module, AutoclickerConfig config) {
        module.add(new GuiSetting.Toggle("break-blocks", "Allow breaking blocks", () -> config.breakBlocks, value -> config.breakBlocks = value));
        module.add(new GuiSetting.Toggle("stop-on-swap", "Stop on item swap", () -> config.stopOnSwap, value -> config.stopOnSwap = value));
        module.add(new GuiSetting.Toggle("stop-sneaking", "Pause while sneaking", () -> config.stopWhileSneaking, value -> config.stopWhileSneaking = value));
        module.add(new GuiSetting.Toggle("whitelist-only", "Whitelist only", () -> config.favouriteItems, value -> config.favouriteItems = value));
        module.add(new GuiSetting.Toggle("block-breaker", "Block Dungeon Breaker", () -> config.blockDungeonBreaker, value -> config.blockDungeonBreaker = value)
            .description("Quoi default: do not autoclick with Dungeon Breaker. Turn this off to allow its normal held mining."));
        addButton(module, config, true);
        addButton(module, config, false);
        module.add(new GuiSetting.Keybind("keybind", "Module toggle key", () -> config.toggleKeyCode == -1 ? 0 : config.toggleKeyCode,
            value -> config.toggleKeyCode = value == 0 ? -1 : value));
    }

    private static void addButton(GuiModule module, AutoclickerConfig config, boolean left) {
        String id = left ? "left" : "right";
        String title = left ? "Left" : "Right";
        java.util.function.BooleanSupplier enabled = () -> left ? config.leftClickEnabled : config.rightClickEnabled;
        module.add(new GuiSetting.Toggle(id + "-enabled", "Enable " + title.toLowerCase() + " click", enabled::getAsBoolean,
            value -> { if (left) config.leftClickEnabled = value; else config.rightClickEnabled = value; }));
        module.add(new GuiSetting.Keybind(id + "-hold", title + " click hold bind", () -> left ? config.leftHoldKey : config.rightHoldKey,
            value -> { if (left) config.leftHoldKey = value; else config.rightHoldKey = value; }).visibleWhen(enabled));
        module.add(new GuiSetting.Mode(id + "-modifiers", title + " hold modifiers", MODIFIERS,
            () -> MODIFIERS.get(left ? config.leftModifiers : config.rightModifiers),
            value -> { if (left) config.leftModifiers = MODIFIERS.indexOf(value); else config.rightModifiers = MODIFIERS.indexOf(value); }).visibleWhen(enabled));
        module.add(new GuiSetting.Number(id + "-min-cps", title + " min CPS", 1, 20, false, " CPS",
            () -> left ? config.minCps : config.rightMinCps, value -> {
                if (left) { config.minCps = value; config.maxCps = Math.max(config.maxCps, value); }
                else { config.rightMinCps = value; config.rightMaxCps = Math.max(config.rightMaxCps, value); }
            }).visibleWhen(enabled));
        module.add(new GuiSetting.Number(id + "-max-cps", title + " max CPS", 1, 20, false, " CPS",
            () -> left ? config.maxCps : config.rightMaxCps, value -> {
                if (left) { config.maxCps = value; config.minCps = Math.min(config.minCps, value); }
                else { config.rightMaxCps = value; config.rightMinCps = Math.min(config.rightMinCps, value); }
            }).visibleWhen(enabled));
        java.util.function.BooleanSupplier showList = () -> enabled.getAsBoolean() && config.favouriteItems;
        module.add(new GuiSetting.Text(id + "-items", title + " saved item keys", false, 4096,
            () -> String.join("; ", config.favourites(left)), value -> {
                var entries = new ArrayList<>(Arrays.stream(value.split(";")).map(String::trim).filter(item -> !item.isEmpty()).distinct().toList());
                if (left) config.favouriteItemsLeft = entries; else config.favouriteItemsRight = entries;
            }).description("Semicolon-separated item UUIDs, SkyBlock IDs or names. Add the held item with the button below.").visibleWhen(showList));
        for (String action : new String[]{"add", "remove", "clear"}) {
            String label = action.equals("clear") ? "Clear " + id + " item list"
                : (action.equals("add") ? "Add held item to " : "Remove held item from ") + id + " list";
            module.add(new GuiSetting.Action(id + "-" + action + "-item", label,
                () -> AutoclickerClient.editFavourite(left, action)).visibleWhen(showList));
        }
    }
}
