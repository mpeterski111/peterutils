package com.peter.peterutils.general.autoclicker;

import com.carnage.modernui.core.GuiModule;
import com.carnage.modernui.core.GuiSetting;
import java.lang.classfile.ClassFile;
import java.lang.classfile.instruction.InvokeInstruction;
import java.util.ArrayDeque;
import java.util.ArrayList;

public final class ClickSchedulerChecks {
    public static void main(String[] args) throws Exception {
        var session = new HoldSession();
        session.update(true, true, false, true, 0, true);
        check(session.allowed(true) && session.allowed(false), "ordinary held binds are allowed");
        session.update(true, false, true, true, 0, true);
        session.update(true, false, false, true, 0, true);
        check(!session.allowed(true) && session.allowed(false), "menu close blocks only the held side");
        session.update(false, false, false, true, 0, true);
        session.update(true, false, false, true, 0, true);
        check(session.allowed(true), "release and repress rearms clicking");
        session.update(true, true, false, true, 1, true);
        check(!session.allowed(true) && !session.allowed(false), "item swap blocks both held binds");
        session.reset();
        session.update(true, false, false, true, 0, false);
        session.update(true, false, false, true, 1, false);
        check(session.allowed(true), "disabled stop-on-swap does not interrupt clicking");
        session.update(false, false, false, false, 1, false);
        session.update(true, false, false, true, 1, false);
        check(!session.allowed(true), "focus return cannot restart a still-held bind");
        session.reset();
        check(session.allowed(true) && session.allowed(false), "world reset clears old session blocks");

        var timer = new FakeTimer();
        var client = new ArrayDeque<Runnable>();
        boolean[] allowed = {true, true};
        boolean[] mining = {false};
        int[] clicks = {0, 0};
        var left = new ClickLoop(client::add, timer, () -> allowed[0], () -> mining[0], () -> clicks[0]++, () -> 80);
        var right = new ClickLoop(client::add, timer, () -> allowed[1], () -> false, () -> clicks[1]++, () -> 100);
        left.start();
        right.start();
        for (int i = 0; i < 1000 && timer.nextDue() <= 10000; i++) {
            timer.fire();
            drain(client);
        }
        check(clicks[0] == 126 && clicks[1] == 101, "both millisecond loops run continuously at independent rates");
        left.start();
        check(clicks[0] == 126, "repeated start does not create duplicate jobs");
        mining[0] = true;
        int before = clicks[0];
        for (int i = 0; i < 30; i++) { timer.fire(); drain(client); }
        check(left.running() && clicks[0] == before && clicks[1] > 101, "mining pauses left pulses without stopping right clicks");
        mining[0] = false;
        for (int i = 0; i < 4; i++) { timer.fire(); drain(client); }
        check(clicks[0] > before, "left clicks resume after leaving a breakable block");
        allowed[0] = false;
        before = clicks[0];
        for (int i = 0; i < 4; i++) { timer.fire(); drain(client); }
        check(!left.running() && clicks[0] == before, "physical release prevents any further queued clicks");
        right.stop();
        var staleTimer = new FakeTimer();
        var staleClient = new ArrayDeque<Runnable>();
        int[] staleClicks = {0};
        var stale = new ClickLoop(staleClient::add, staleTimer, () -> true, () -> false, () -> staleClicks[0]++, () -> 50);
        stale.start();
        staleTimer.fire();
        check(staleClicks[0] == 1, "timer worker never clicks off the client thread");
        stale.stop();
        stale.start();
        drain(staleClient);
        check(staleClicks[0] == 2, "cancelled queued deliveries cannot leak into a new hold");
        staleTimer.fire();
        staleTimer.fire();
        check(staleClient.size() == 1, "a stalled client cannot accumulate an unbounded click backlog");
        stale.stop();
        drain(staleClient);

        var config = new AutoclickerConfig();
        check(config.leftClickEnabled && !config.rightClickEnabled && config.blockDungeonBreaker, "safe migration preserves left-only clicking and Quoi's breaker default");
        config.minCps = config.maxCps = 12.5;
        config.rightMinCps = config.rightMaxCps = 20;
        check(config.clickDelayMs(true) == 80 && config.clickDelayMs(false) == 50, "fractional left and independent right CPS become millisecond delays");
        var module = new GuiModule("autoclicker", "Autoclicker", "", "General", false, () -> config.enabled, value -> config.enabled = value);
        AutoclickerSettings.addTo(module, config);
        check(module.settings.size() == 24, "full dual-button controls and whitelist actions are present");
        check(!setting(module, "right-min-cps").isVisible(), "disabled side hides its dependent controls");
        ((GuiSetting.Toggle) setting(module, "right-enabled")).set(true);
        check(setting(module, "right-min-cps").isVisible(), "enabled side shows its own CPS");
        check(!setting(module, "left-items").isVisible(), "whitelist editor hides when filtering is off");
        ((GuiSetting.Toggle) setting(module, "whitelist-only")).set(true);
        check(setting(module, "left-items").isVisible() && setting(module, "right-items").isVisible(), "separate lists show when whitelisting is enabled");
        ((GuiSetting.Text) setting(module, "left-items")).set("UUID1; ITEM_ID; UUID1");
        check(config.favouriteItemsLeft.size() == 2 && config.favouriteItemsRight.isEmpty(), "editing a list deduplicates and leaves the other side untouched");

        try (var input = ClickSchedulerChecks.class.getResourceAsStream("/com/peter/peterutils/general/autoclicker/AutoclickerClient.class")) {
            var calls = ClassFile.of().parse(input.readAllBytes()).methods().stream()
                .flatMap(method -> method.code().stream()).flatMap(code -> code.elementStream())
                .filter(element -> element instanceof InvokeInstruction).map(element -> (InvokeInstruction) element).toList();
            check(calls.stream().anyMatch(call -> call.name().equalsString("click") && call.owner().asInternalName().equals("net/minecraft/client/KeyMapping")), "click delivery uses public KeyMapping.click");
            check(calls.stream().noneMatch(call -> call.name().equalsString("getClickCount")), "Noamm press/release counter pulses are removed");
            check(calls.stream().anyMatch(call -> call.name().equalsString("isMouseButtonDown")), "held input uses native mouse polling");
        }
        var poll = com.peter.peterutils.MinecraftVersionCompat.class.getDeclaredField("MOUSE_DOWN");
        poll.setAccessible(true);
        check(poll.get(null) != null, "native polling API exists for this version");
        System.out.println("Dual click loops, cancellation, menu/swap/focus rearming, mining and full settings checks passed.");
    }

    private static GuiSetting setting(GuiModule module, String id) {
        return module.settings.stream().filter(value -> value.id.equals(id)).findFirst().orElseThrow();
    }

    private static void drain(ArrayDeque<Runnable> queue) {
        while (!queue.isEmpty()) queue.remove().run();
    }

    private static final class FakeTimer implements ClickLoop.Timer {
        long now;
        final ArrayList<Task> tasks = new ArrayList<>();
        record Task(long due, Runnable run, boolean[] cancelled) implements ClickLoop.Pending {
            public void cancel() { cancelled[0] = true; }
        }
        public ClickLoop.Pending after(long delay, Runnable task) {
            var pending = new Task(now + delay, task, new boolean[1]);
            tasks.add(pending);
            return pending;
        }
        long nextDue() {
            return tasks.stream().filter(task -> !task.cancelled()[0]).mapToLong(Task::due).min().orElse(Long.MAX_VALUE);
        }
        void fire() {
            var task = tasks.stream().filter(entry -> !entry.cancelled()[0]).min(java.util.Comparator.comparingLong(Task::due)).orElse(null);
            if (task == null) return;
            tasks.remove(task);
            now = task.due();
            task.run().run();
        }
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
