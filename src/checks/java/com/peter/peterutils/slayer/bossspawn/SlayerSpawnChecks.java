package com.peter.peterutils.slayer.bossspawn;

import com.google.gson.Gson;
import java.lang.classfile.ClassFile;
import java.lang.classfile.instruction.InvokeInstruction;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public final class SlayerSpawnChecks {
    public static void main(String[] args) throws Exception {
        var boss = SlayerSpawnState.Kind.BOSS;
        var mini = SlayerSpawnState.Kind.MINIBOSS;
        for (String name : List.of("Revenant Horror", "Atoned Horror", "Tarantula Broodfather", "Primordial Broodfather",
            "Sven Packmaster", "Packmaster Soul", "Voidgloom Seraph", "Inferno Demonlord", "Riftstalker Bloodfiend")) {
            check(SlayerSpawnState.matches(boss, "§cSLAYER BOSS! §r§eThe §c☠ " + name + " §espawned!"), "own boss: " + name);
            check(SlayerSpawnState.matches(boss, "SLAYER BOSS! The " + name + " spawned!"), "no-skull variation: " + name);
            check(!SlayerSpawnState.matches(mini, "SLAYER BOSS! The ☠ " + name + " spawned!"), "boss cannot trigger miniboss alert");
        }
        check(SlayerSpawnState.matches(boss, "SLAYER BOSS! The ☠\uFE0F Packmaster Soul spawned!"), "skull variation selector");
        check(SlayerSpawnState.matches(boss, "SLAYER BOSS! The New Slayer Type spawned!"), "new slayer names do not require a per-mob patch");
        for (String name : List.of("Revenant Sycophant", "Atoned Revenant", "Tarantula Beast", "Primordial Viscount", "Sven Alpha",
            "Follower Soul", "Primal Soul", "Voidcrazed Maniac", "Burningsoul Demon")) {
            check(SlayerSpawnState.matches(mini, "MINIBOSS! A " + name + " spawned!"), "own miniboss: " + name);
            check(!SlayerSpawnState.matches(boss, "MINIBOSS! A " + name + " spawned!"), "miniboss cannot trigger boss alert");
        }
        check(SlayerSpawnState.matches(mini, "MINIBOSS! An Atoned Champion spawned!"), "alternate miniboss article");
        for (String text : List.of("", "boss spawned", "[Lv500] Packmaster Soul", "OtherPlayer's SLAYER BOSS",
            "Spawned by: OtherPlayer", "Party > OtherPlayer: SLAYER BOSS! The ☠ Packmaster Soul spawned!",
            "OtherPlayer: MINIBOSS! A Follower Soul spawned!", "[Guild] OtherPlayer: MINIBOSS! A Primal Soul spawned!",
            "You received kill credit for assisting on a slayer miniboss!", "No Wolf Slayer Boss found!",
            "SLAYER BOSS! The ☠ Packmaster Soul spawned!\nOther text", "MINIBOSS! A Follower Soul spawned! Extra text")) {
            check(!SlayerSpawnState.matches(boss, text) && !SlayerSpawnState.matches(mini, text), "ignore unrelated or other-player text: " + text);
        }
        check(!SlayerSpawnState.matches(boss, null) && !SlayerSpawnState.matches(mini, null), "null messages ignored");
        timing();
        config();
        wired("com/peter/peterutils/PeterUtilsClient", "register");
        wired("com/peter/peterutils/PeterUtilsGuiAdapter", "module");
        wired("com/peter/peterutils/PeterUtilsGuiAdapter", "minibossModule");
        wired("com/peter/peterutils/mixin/general/autoclicker/AutoclickerHudMixin", "render");
        wired("com/peter/peterutils/mixin/f7/DungeonTimingPacketMixin", "onServerMessage");
        System.out.println("Own slayer boss/miniboss notices, title timing, independent settings and integration checks passed.");
    }

    private static void timing() {
        var clock = new AtomicLong();
        var state = new SlayerSpawnState(SlayerSpawnState.Kind.BOSS, clock::get);
        String notice = "SLAYER BOSS! The ☠ Packmaster Soul spawned!";
        check(!state.visible(), "seeing an existing boss does not start a title");
        check(state.receive(notice, 2) && state.visible(), "own server notice starts title");
        clock.set(100_000_000L);
        check(!state.receive(notice, 2), "duplicate packet cannot extend title");
        clock.set(2_000_000_000L);
        check(!state.visible(), "duplicate did not reset exact expiry");
        check(state.receive(notice, 2), "next genuine spawn can alert again");
        state.dismiss();
        check(!state.visible() && !state.receive(notice, 2), "newer title dismisses prior one while retaining duplicate protection");
        state.clear();
        check(!state.visible() && state.receive(notice, 2), "world/disable reset clears state and duplicate history");
        state.clear();
        state.preview(1);
        check(state.visible() && state.isPreview(), "preview works without a real spawn");
        clock.addAndGet(1_000_000_000L);
        check(!state.visible() && !state.isPreview(), "preview expires");
        var mini = new SlayerSpawnState(SlayerSpawnState.Kind.MINIBOSS, clock::get);
        check(mini.receive("MINIBOSS! A Follower Soul spawned!", 2), "new T5 mini from the local game log");
        check(!state.visible(), "miniboss has independent state");
        check("boss spawned".equals(SlayerSpawnState.Kind.BOSS.title) && "miniboss spawned".equals(SlayerSpawnState.Kind.MINIBOSS.title),
            "titles use requested lowercase text");
    }

    private static void config() {
        var gson = new Gson();
        var config = gson.fromJson("{\"boss\":{\"enabled\":false,\"showTitle\":false,\"scale\":99,\"duration\":-1,\"textRgb\":-1},\"miniboss\":null}", SlayerSpawnConfig.class);
        config.normalize();
        check(!config.boss.enabled && !config.boss.showTitle && config.boss.scale == 4 && config.boss.duration == 0.5
            && config.boss.textRgb == 0xFFFFFF, "boss preferences preserved and bounded");
        check(config.miniboss.enabled && config.miniboss.showTitle && config.miniboss.scale == 2 && config.miniboss.textRgb == 0xFFAA00,
            "missing mini preferences get their independent defaults");
        config.boss.scale = Double.NaN;
        config.miniboss.scale = 3;
        config.miniboss.textRgb = 0x123456;
        config.normalize();
        var restored = gson.fromJson(gson.toJson(config), SlayerSpawnConfig.class);
        restored.normalize();
        check(restored.boss.scale == 2 && restored.miniboss.scale == 3 && restored.miniboss.textRgb == 0x123456,
            "independent scales and colors persist");
    }

    private static void wired(String caller, String method) throws Exception {
        try (var input = SlayerSpawnChecks.class.getClassLoader().getResourceAsStream(caller + ".class")) {
            var model = ClassFile.of().parse(input.readAllBytes());
            check(model.methods().stream().flatMap(m -> m.code().stream()).flatMap(c -> c.elementStream())
                .anyMatch(element -> element instanceof InvokeInstruction call
                    && call.owner().asInternalName().equals("com/peter/peterutils/slayer/bossspawn/SlayerBossSpawned")
                    && call.name().equalsString(method)), caller + " calls " + method);
        }
    }

    private static void check(boolean valid, String message) { if (!valid) throw new AssertionError(message); }
}
