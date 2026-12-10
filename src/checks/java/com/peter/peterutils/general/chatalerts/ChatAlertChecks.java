package com.peter.peterutils.general.chatalerts;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import com.carnage.modernui.core.GuiSetting;
import java.util.function.UnaryOperator;
import java.util.concurrent.atomic.AtomicLong;

public final class ChatAlertChecks {
    public static void main(String[] args) {
        check(ChatAlertState.matches("Party > [MVP+] FnLover: Ready!", "§9Party > §b[MVP+] FnLover§f: Ready!"),
            "color formatting does not change the visible exact message");
        check(ChatAlertState.matches("  Ready!\n", "Ready!"), "outer whitespace from pasted lines is ignored");
        check(!ChatAlertState.matches("Ready!", "ready!"), "case must match");
        check(!ChatAlertState.matches("Ready!", "Ready"), "punctuation must match");
        check(!ChatAlertState.matches("Ready!", "Not Ready!"), "substring matches do not fire");
        check(!ChatAlertState.matches("Ready!", "FnLover: Ready!"), "sender prefix is part of the exact line");
        check(!ChatAlertState.matches("Two words", "Two  words"), "internal whitespace remains significant");
        check(!ChatAlertState.matches("", "") && !ChatAlertState.matches("§c  ", " "), "blank triggers never fire");
        check(!ChatAlertState.matches(null, "Anything"), "missing trigger is safe");

        var now = new AtomicLong();
        var state = new ChatAlertState(now::get);
        check(!state.receive(false, "Ready!", "Go", "Ready!", 2) && state.text() == null, "disabled module does not create titles");
        check(state.receive(true, "Ready!", "Go", "Ready!", 2) && state.text().equals("Go"), "configured title appears on an exact match");
        now.set(1_999_000_000L);
        check(state.text().equals("Go"), "title stays until the configured duration ends");
        now.set(2_000_000_000L);
        check(state.text() == null, "title expires at its deadline");
        state.receive(true, "Ready!", "", "§aReady!", 2);
        check(state.text().equals("Ready!"), "blank custom title uses the matching message");
        now.set(3_000_000_000L);
        state.receive(true, "Ready!", "Again", "Ready!", 2);
        now.set(4_100_000_000L);
        check(state.text().equals("Again"), "repeated exact matches restart the full duration");
        check(!state.receive(true, "Ready!", "Wrong", "Not Ready!", 2), "unrelated messages leave the current title alone");
        now.set(5_000_000_000L);
        check(state.text() == null, "unrelated messages cannot prolong a title");
        state.preview("", "", 2);
        check(state.isPreview() && state.text().equals("Custom alert"), "empty settings still have a usable preview");
        check(!state.receive(false, "Ready!", "Wrong", "Ready!", 2) && state.isPreview(), "disabled incoming chat does not overwrite a preview");
        state.clear();
        check(state.text() == null && !state.isPreview(), "disable, disconnect and world reset remove all pending titles");
        state.receive(true, "Ready!", "Go", "Ready!", Double.NaN);
        now.addAndGet(2_000_000_000L);
        check(state.text() == null, "invalid duration falls back to two seconds");
        state.receive(true, "Ready!", "Go", "Ready!", -1);
        now.addAndGet(500_000_000L);
        check(state.text() == null, "duration has a safe lower bound");
        now.set(Long.MAX_VALUE - 1_000_000_000L);
        state.receive(true, "Ready!", "Go", "Ready!", 2);
        now.addAndGet(1_500_000_000L);
        check(state.text().equals("Go"), "monotonic clock overflow does not expire a title early");
        now.addAndGet(500_000_000L);
        check(state.text() == null, "deadline works across monotonic clock overflow");

        var config = new Gson().fromJson("{\"trigger\":null,\"title\":null,\"seconds\":-20,\"scale\":200,\"textRgb\":-1}", ChatAlertsConfig.class);
        config.normalize();
        var alert = config.selected();
        check(alert.trigger.isEmpty() && alert.title.isEmpty(), "missing config text becomes empty");
        check(alert.seconds == 0.5 && alert.scale == 4 && alert.textRgb == 0xFFFFFF, "loaded config values are bounded");
        alert.trigger = "x".repeat(1500);
        alert.title = "x".repeat(300);
        alert.scale = Double.POSITIVE_INFINITY;
        config.normalize();
        check(alert.trigger.length() == 1024 && alert.title.length() == 160 && alert.scale == 2, "oversized text and invalid size normalize safely");
        var roundTrip = new Gson().fromJson(new Gson().toJson(config), ChatAlertsConfig.class);
        roundTrip.normalize();
        check(roundTrip.selected().trigger.equals(alert.trigger) && roundTrip.selected().title.equals(alert.title), "custom text survives config serialization");
        multipleAlerts();
        System.out.println("Custom Chat Alerts matching, timing, multiple rules, selector, migration and configuration checks passed.");
    }

    private static void multipleAlerts() {
        var gson = new Gson();
        var config = gson.fromJson("{\"enabled\":true,\"trigger\":\"First message\",\"title\":\"First title\",\"seconds\":3,\"scale\":1.25,\"textRgb\":16711680}", ChatAlertsConfig.class);
        config.normalize();
        var first = config.selected();
        check(config.alerts.size() == 1 && config.enabled && first.enabled && first.trigger.equals("First message")
            && first.title.equals("First title") && first.seconds == 3 && first.scale == 1.25 && first.textRgb == 0xFF0000,
            "single-alert settings migrate without losing the trigger, style or enabled state");
        var saved = JsonParser.parseString(gson.toJson(config)).getAsJsonObject();
        check(saved.has("alerts") && !saved.has("trigger") && !saved.has("title"), "migrated JSON only saves the rule list");
        var selector = new GuiSetting.Mode("alert", "Editing alert", config::labels, config::selectedLabel, config::selectLabel);
        config.addAlert();
        var second = config.selected();
        second.name = "Second warning";
        second.trigger = "Second message";
        second.title = "Second title";
        second.seconds = 5;
        second.scale = 2.75;
        second.textRgb = 0x00FF00;
        check(selector.options().size() == 2 && selector.get().contains("Second warning"), "new alerts immediately appear in the existing selector");
        check(config.match("First message", UnaryOperator.identity()) == first && config.match("Second message", UnaryOperator.identity()) == second,
            "every enabled rule can trigger regardless of which one is being edited");
        selector.set(selector.options().getFirst());
        var matched = config.match("Second message", UnaryOperator.identity());
        check(config.selected() == first && matched == second && matched.seconds == 5 && matched.scale == 2.75 && matched.textRgb == 0x00FF00,
            "matching rule supplies its own title style, not the selected editor's style");
        second.enabled = false;
        check(config.match("Second message", UnaryOperator.identity()) == null, "individual rules can be disabled");
        second.enabled = true;
        config.enabled = false;
        check(config.match("First message", UnaryOperator.identity()) == null, "global toggle disables every rule");
        config.enabled = true;
        config.addAlert();
        var duplicate = config.selected();
        duplicate.trigger = first.trigger;
        check(config.match("First message", UnaryOperator.identity()) == first, "duplicate triggers choose the first enabled rule deterministically");
        first.enabled = false;
        check(config.match("First message", UnaryOperator.identity()) == duplicate, "disabled earlier duplicate cannot block a later rule");
        check(selector.options().size() == 3, "selector options grow without reopening the GUI");
        selector.cycle(-1);
        check(config.selected() == second, "selector navigation updates the edited rule");
        config.deleteSelected();
        check(selector.options().size() == 2 && config.selected() == duplicate, "deleting the selected alert keeps the selector valid");
        var reloaded = gson.fromJson(gson.toJson(config), ChatAlertsConfig.class);
        reloaded.normalize();
        check(reloaded.alerts.size() == 2 && !reloaded.alerts.getFirst().enabled && reloaded.selectedAlert == 1,
            "all rules and selection survive saving and reloading");
        while (config.selected() != null) config.deleteSelected();
        check(selector.get().equals("No alerts") && config.match("First message", UnaryOperator.identity()) == null,
            "deleting all alerts leaves a safe empty editor");
        reloaded = gson.fromJson(gson.toJson(config), ChatAlertsConfig.class);
        reloaded.normalize();
        check(reloaded.alerts.isEmpty(), "an intentionally empty list never resurrects a migrated alert");
        config.addAlert();
        check(config.alerts.size() == 1 && selector.options().size() == 1 && config.selected() != null,
            "Add alert still works after deleting every entry");
        var malformed = gson.fromJson("{\"alerts\":[null,{\"name\":null,\"trigger\":null,\"title\":null,\"enabled\":false}],\"selectedAlert\":99}", ChatAlertsConfig.class);
        malformed.normalize();
        check(malformed.alerts.size() == 1 && malformed.selectedAlert == 0 && malformed.selected().trigger.isEmpty()
            && !malformed.selected().enabled, "null rows and stale selection normalize without enabling disabled alerts");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
