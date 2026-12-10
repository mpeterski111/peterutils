package com.peter.peterutils.general.ragtimer;

import com.google.gson.Gson;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.resources.Identifier;

import java.lang.classfile.ClassFile;
import java.lang.classfile.instruction.InvokeInstruction;
import java.util.concurrent.atomic.AtomicLong;

public final class RagTimerChecks {
    public static void main(String[] args) throws Exception {
        state();
        cues();
        config();
        wired("com/peter/peterutils/PeterUtilsClient", "register");
        wired("com/peter/peterutils/PeterUtilsGuiAdapter", "module");
        wired("com/peter/peterutils/mixin/general/autoclicker/AutoclickerHudMixin", "render");
        wired("com/peter/peterutils/mixin/general/etherwarp/EtherwarpUseMixin", "onUse");
        wired("com/peter/peterutils/mixin/f7/DungeonTimingPacketMixin", "onGamePacket");
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        check(!SoundEvents.WOLF_SOUNDS.isEmpty(), "Minecraft wolf sound variants available");
        for (var variant : SoundEvents.WOLF_SOUNDS.values()) {
            var id = variant.adultSounds().deathSound().value().location();
            check(RagTimer.castSound(id, 1.4920635f, 0), "actual wolf variant cast cue: " + id);
            check(!RagTimer.castSound(id, 1f, 0), "ordinary wolf death pitch ignored");
        }
        check(!RagTimer.castSound(Identifier.fromNamespaceAndPath("minecraft", "entity.cat.death"), 1.4920635f, 0), "different mob ignored");
        System.out.println("Rag Timer confirmation, countdown, cancellation, item, packet cue and integration checks passed.");
    }

    private static void state() {
        var clock = new AtomicLong();
        var state = new RagTimerState(clock::get);
        check(!state.confirm(), "unrelated cast cue without a local use cannot start timer");
        check(state.arm(), "first local attempt arms detection");
        check(state.text(true, true) == null && !state.buff(), "a click alone does not claim a channel or buff");
        check(!state.arm(), "holding right-click does not reset the attempt");
        clock.set(200_000_000L);
        state.acknowledge();
        check("Rag channel: 3.0s".equals(state.text(true, true)), "server acknowledgement starts channel title");
        check("Rag channel: 3000ms".equals(state.text(true, true, true)), "channel milliseconds");
        check(state.text(true, false) == null, "channel title can be hidden");
        clock.set(700_000_000L);
        state.acknowledge();
        check("Rag channel: 2.5s".equals(state.text(true, true)), "duplicate acknowledgement cannot restart channel");
        check(!state.confirm(), "immediate unrelated sound cannot finish a three-second channel");
        clock.set(3_200_000_000L);
        check(state.confirm(), "server cast confirms buff");
        check("Rag: 10.0s".equals(state.text(true, true)), "buff gets a full ten seconds after confirmation");
        check(!state.confirm() && !state.arm(), "duplicate sound and clicks cannot extend active buff");
        clock.set(3_879_000_000L);
        check("Rag: 9321ms".equals(state.text(true, true, true)), "buff uses actual milliseconds, without rounding to tenths");
        check("9321ms".equals(state.text(false, true, true)), "milliseconds work with label disabled");
        clock.set(3_879_500_001L);
        check("9321ms".equals(state.text(false, true, true)), "partial milliseconds round up while still active");
        clock.set(3_900_000_000L);
        state.swapped();
        state.cancel();
        check("9.3s".equals(state.text(false, true)), "confirmed buff survives weapon swaps and damage cancellation messages");
        clock.set(13_200_000_000L);
        check(state.text(true, true) == null && !state.buff(), "title disappears exactly at expiry");
        check(state.text(true, true, true) == null, "no stuck zero-millisecond title");

        state.arm();
        state.acknowledge();
        clock.addAndGet(1_000_000_000L);
        state.cancel();
        clock.addAndGet(2_000_000_000L);
        check(!state.confirm() && state.text(true, true) == null, "cancelled channel cannot later become a buff");
        state.arm();
        state.acknowledge();
        clock.addAndGet(3_100_000_000L);
        check(state.text(true, true) == null && !state.buff(), "elapsed channel alone never fabricates a buff");
        clock.addAndGet(3_000_000_000L);
        check(!state.confirm(), "missing acknowledgement/cast cue times out without a buff");

        state.arm();
        clock.addAndGet(500_000_000L);
        state.swapped();
        clock.addAndGet(2_500_000_000L);
        check(!state.confirm(), "early weapon swap cancels pending channel");
        state.arm();
        clock.addAndGet(3_000_000_000L);
        state.swapped();
        check(state.confirm(), "late swap allows already-cast server cue in transit");
        state.clear();
        check(!state.confirm() && !state.buff(), "disable, death or world reset clears pending and active state");
        state.preview();
        check(state.isPreview() && "Rag: 10.0s".equals(state.text(true, true)), "preview uses real countdown presentation");
        state.arm();
        check(!state.isPreview() && !state.buff(), "real use replaces preview without pretending to cast");
        state.clear();
    }

    private static void cues() {
        check(RagCues.cancelled("§cRagnarock was cancelled due to taking damage!"), "current cancellation from local server log");
        check(RagCues.cancelled("Ragnarock was cancelled due to being hit!"), "legacy cancellation");
        check(!RagCues.cancelled("Party > Player: Ragnarock was cancelled due to taking damage!"), "player chat cannot cancel timer");
        check(RagCues.used("Used Ragnarock! (500 Mana)", false), "system use confirmation");
        check(RagCues.used("500/1000❤   §bUsed Ragnarock! (500 Mana)   400✎", true), "actionbar use acknowledgement");
        check(!RagCues.used("Party > Player: Used Ragnarock!", false), "player chat cannot acknowledge use");
        check(!RagCues.used("Used Wither Impact!", true), "different ability ignored");
        check(RagCues.failed("This ability is on cooldown for 10s.") && RagCues.failed("You do not have enough mana to do this!"), "rejected uses clear pending state");
        check(!RagCues.failed("Party > Player: Not enough mana!"), "player chat cannot reject use");
        check(RagCues.castSound(true, 1.4920635f, 6.25), "nearby expected cast cue");
        check(!RagCues.castSound(true, 1.4920635f, 9), "distant caster ignored");
        check(!RagCues.castSound(true, Float.NaN, 0) && !RagCues.castSound(true, 1.4920635f, Double.NaN), "invalid packet values ignored");
        var root = new CompoundTag();
        root.putString("id", "RAGNAROCK_AXE");
        check(RagCues.item(root), "modern item ID");
        var nested = new CompoundTag();
        nested.put("ExtraAttributes", root);
        check(RagCues.item(nested), "legacy nested item ID");
        root.putString("id", "ASPECT_OF_THE_VOID");
        check(!RagCues.item(root) && !RagCues.item(null), "other or missing item metadata ignored");
    }

    private static void config() {
        var config = new Gson().fromJson("{\"enabled\":false,\"scale\":99,\"verticalPercent\":-20,\"buffRgb\":-1}", RagTimerConfig.class);
        config.normalize();
        check(!config.enabled && config.scale == 4 && config.verticalPercent == 0 && config.buffRgb == 0xFFFFFF, "saved config preserved and bounded");
        config.scale = Double.NaN;
        config.normalize();
        check(config.scale == 2 && config.showChannel && config.showLabel, "missing fields and nonfinite values use defaults");
    }

    private static void wired(String caller, String method) throws Exception {
        try (var stream = RagTimerChecks.class.getClassLoader().getResourceAsStream(caller + ".class")) {
            var model = ClassFile.of().parse(stream.readAllBytes());
            check(model.methods().stream().flatMap(m -> m.code().stream()).flatMap(c -> c.elementStream())
                .anyMatch(e -> e instanceof InvokeInstruction call && call.owner().asInternalName().equals("com/peter/peterutils/general/ragtimer/RagTimer")
                    && call.name().equalsString(method)), caller + " calls RagTimer." + method);
        }
    }

    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
