package com.peter.peterutils.slayer.sven;

import net.minecraft.SharedConstants;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.Bootstrap;

import java.util.List;

public final class SvenChecks {
    private static final SvenTargetTracker.Point TAG_A = new SvenTargetTracker.Point(0, 2, 0);
    private static final SvenTargetTracker.Point TAG_B = new SvenTargetTracker.Point(5, 2, 0);
    private static final SvenTargetTracker.Chief A = chief(1, 0, false);
    private static final SvenTargetTracker.Chief B = chief(2, 5, false);

    private static void visibilityAndFill() {
        check(SvenVisibility.hide(false, 100, 1), "empty chief hidden while boss is outside wolves");
        check(!SvenVisibility.hide(true, 1, 1), "possessed chief stays visible");
        check(SvenVisibility.hide(true, 1, 2), "other chiefs hidden during possession");
        check(!SvenVisibility.hide(true, -1, 1), "unknown target cannot hide the correct wolf");
        check(!SvenVisibility.hide(true, 2, 2), "new possession reveals new target");
        var old = new com.google.gson.Gson().fromJson("{\"outline\":false,\"label\":false}", SvenConfig.class);
        check(!old.outline && !old.label && !old.hideUnpossessed, "existing highlight and label preferences survive");
        check("Outline".equals(old.highlightStyle) && old.fillOpacity == 25, "old config keeps outline mode by default");
        var filled = com.peter.peterutils.slayer.SlayerHighlightStyle.from("Filled");
        check(filled.filled && !filled.outline, "filled mode does not draw an extra outline");
        var both = com.peter.peterutils.slayer.SlayerHighlightStyle.from("Both");
        check(both.filled && both.outline, "both mode draws fill and outline");
        check(com.peter.peterutils.slayer.SlayerHighlightStyle.fillColor(0x123456, 25) == 0x40123456, "configured fill opacity");
        check(com.peter.peterutils.slayer.SlayerHighlightStyle.fillColor(0x123456, 0) == 0x00123456, "zero opacity is transparent");
        check(com.peter.peterutils.slayer.SlayerHighlightStyle.fillColor(0x123456, 100) == 0xFF123456, "full opacity");
        check(com.peter.peterutils.slayer.SlayerHighlightStyle.from(null).outline, "invalid mode falls back to outline");
    }

    public static void main(String[] args) {
        visibilityAndFill();
        visibilityHook();
        names();
        overlappingBoss();
        persistentPossession();
        var tracker = new SvenTargetTracker();
        tracker.update(100, false, TAG_A, List.of(A, B));
        check(tracker.target() == 100, "visible boss is the target");
        tracker.update(100, true, TAG_A, List.of(A, B));
        check(tracker.target() == -1, "one proximity sample cannot choose a wolf");
        for (int i = 0; i < 4; i++) tracker.update(100, true, TAG_A, List.of(A, B));
        check(tracker.target() == 1, "sustained floating name tag selects its chief");
        tracker.update(100, true, TAG_B, List.of(A, B));
        check(tracker.target() == 1, "one noisy sample does not flicker to another wolf");
        for (int i = 0; i < 7; i++) tracker.update(100, true, TAG_B, List.of(A, B));
        check(tracker.target() == 2, "sustained new evidence replaces the previous target");
        tracker.update(100, true, TAG_B, List.of(A, chief(2, 5, true)));
        check(tracker.target() != 2, "stunned chief immediately loses selection");
        tracker.clear();
        tracker.update(100, true, new SvenTargetTracker.Point(30, 2, 0), List.of(A, B));
        tracker.soul(new SvenTargetTracker.Point(5, 0.5, 0));
        check(tracker.target() == 2, "paired soul particle identifies an otherwise unknown chief");
        for (int i = 0; i < 20; i++) tracker.update(100, true, null, List.of(A, B));
        check(tracker.target() == 2, "confirmed target stays outlined during gaps in particle and tag evidence");
        tracker.soul(new SvenTargetTracker.Point(0, 0.5, 0));
        tracker.update(101, true, null, List.of(A, B));
        check(tracker.target() == -1, "another boss cannot inherit a target");
        tracker.soul(new SvenTargetTracker.Point(0, 0.5, 0));
        tracker.update(101, false, TAG_A, List.of(A, B));
        tracker.update(101, true, null, List.of(A, B));
        check(tracker.target() == -1, "each possession starts without old evidence");
        tracker.update(101, true, TAG_A, List.of(A, chief(2, 0.1, false)));
        tracker.soul(new SvenTargetTracker.Point(0, 0.5, 0));
        check(tracker.target() == -1, "overlapping wolves are ambiguous for both cues");
        tracker.update(101, true, TAG_A, List.of(A));
        tracker.soul(new SvenTargetTracker.Point(Double.NaN, 0, 0));
        check(tracker.target() == -1, "invalid coordinates cannot select a wolf");
        tracker.soul(new SvenTargetTracker.Point(0, 0.5, 0));
        tracker.update(101, true, null, List.of());
        check(tracker.target() == -1, "removed or unloaded chief immediately loses selection");
        tracker.update(101, false, TAG_A, List.of(A));
        tracker.clear();
        tracker.soul(new SvenTargetTracker.Point(0, 0.5, 0));
        check(tracker.target() == -1, "disable, disconnect and world reset clear all selection");

        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var soul = new ClientboundLevelParticlesPacket(ParticleTypes.SOUL, false, false, 2, 3, 4, 0, 0, 0, 0, 2);
        check(SvenParticleCue.read(soul).equals(new SvenTargetTracker.Point(2, 3, 4)), "real packet coordinates on the selected Minecraft version");
        check(SvenParticleCue.read(new ClientboundLevelParticlesPacket(ParticleTypes.SOUL, false, false,
            2, 3, 4, 0, 0, 0, 0, 1)) == null, "unrelated soul particle counts ignored");
        check(SvenParticleCue.read(new ClientboundLevelParticlesPacket(ParticleTypes.FLAME, false, false,
            2, 3, 4, 0, 0, 0, 0, 2)) == null, "other attack and cosmetic particles ignored");
        System.out.println("Sven ownership, possession transitions, target selection and particle packet checks passed.");
    }

    private static void names() {
        check(SvenNames.boss("§cPackmaster Soul §a40M❤"), "formatted T5 boss tag");
        check(!SvenNames.boss("Sven Packmaster"), "older Sven tiers do not enable this solver");
        check(SvenNames.chief("[Lv400] Explosive Wolf 2M") == SvenNames.Chief.EXPLOSIVE, "chief archetype from name tag");
        check(SvenNames.chief("Wolf") == null, "normal wolves and pets ignored");
        check(SvenNames.owner("§eFnLover's SLAYER BOSS", "fnlover") == 1, "own boss owner line");
        check(SvenNames.owner("Spawned by: [MVP+] FnLover", "fnlover") == 1, "ranked owner line");
        check(SvenNames.owner("OtherPerson’s SLAYER BOSS", "fnlover") == -1, "another player's fight excluded");
        check(SvenNames.owner("NotFnLover's SLAYER BOSS", "fnlover") == -1, "owner comparison uses the entire username");
        check(SvenNames.owner("Warrior Wolf", "fnlover") == 0, "unknown owner is not treated as own");
    }

    private static void overlappingBoss() {
        var position = new SvenTargetTracker.Point(0, 0, 0);
        var invisibleBoss = new SvenTagAssociation.Body(100, position);
        var possessed = new SvenTagAssociation.Body(1, position);
        var other = new SvenTagAssociation.Body(2, new SvenTargetTracker.Point(5, 0, 0));
        var bodies = List.of(invisibleBoss, possessed, other);
        check(SvenTagAssociation.body(TAG_A, bodies, -1) == -1, "original boss/pup overlap is ambiguous without excluding the boss");
        int selected = SvenTagAssociation.body(TAG_A, bodies, 100);
        check(selected == 1, "chief tag resolves to possessed pup even when the invisible boss occupies the same position");
        var tracker = new SvenTargetTracker();
        for (int i = 0; i < 5; i++) tracker.update(100, true, TAG_A, List.of(chief(selected, 0, false), B));
        check(tracker.target() == 1, "overlapping invisible boss no longer leaves the helper searching forever");
        check(SvenTagAssociation.body(TAG_A, List.of(invisibleBoss, possessed,
            new SvenTagAssociation.Body(3, position)), 100) == -1, "two actual overlapping pups still remain ambiguous");
        check(SvenTagAssociation.body(TAG_A, List.of(invisibleBoss), 100) == -1, "invisible boss is never used as a chief body");
        check(SvenTagAssociation.body(new SvenTargetTracker.Point(0, 10, 0), bodies, 100) == -1,
            "unrelated tags above another floor cannot match a pup");
    }

    private static void persistentPossession() {
        var tracker = new SvenTargetTracker();
        tracker.update(100, true, null, List.of(A, B));
        tracker.soul(new SvenTargetTracker.Point(0, 0.5, 0));
        check(tracker.target() == 1, "Ranger possession confirmed");
        for (int i = 0; i < 400; i++) tracker.update(100, true, null, List.of(A, B));
        check(tracker.target() == 1, "Ranger remains selected for a long possession without fresh particles");
        tracker.update(100, true, TAG_A, List.of(A, chief(2, 0.1, false)));
        check(tracker.target() == 1, "a temporary overlap does not hide the confirmed outline");
        tracker.update(100, false, TAG_A, List.of(A, B));
        check(tracker.target() == 100, "outline leaves Ranger when the boss comes out");
        tracker.update(100, true, null, List.of(A, B));
        check(tracker.target() == -1, "a new possession never reuses the previous Ranger selection");
        tracker.soul(new SvenTargetTracker.Point(5, 0.5, 0));
        check(tracker.target() == 2, "a later possession can select a different wolf");
        tracker.update(100, true, null, List.of(A));
        check(tracker.target() == -1, "an unloaded selected wolf still clears immediately");
    }

    private static void visibilityHook() {
        try {
            var loader = SvenChecks.class.getClassLoader();
            try (var target = loader.getResourceAsStream("net/minecraft/client/renderer/entity/EntityRenderDispatcher.class");
                 var hook = loader.getResourceAsStream("com/peter/peterutils/mixin/slayer/SvenVisibilityMixin.class")) {
                var parser = java.lang.classfile.ClassFile.of();
                var targetClass = parser.parse(target.readAllBytes());
                var hookClass = parser.parse(hook.readAllBytes());
                var method = targetClass.methods().stream().filter(m -> m.methodName().equalsString("shouldRender")).findFirst().orElseThrow();
                String descriptor = method.methodType().stringValue();
                String handler = descriptor.substring(0, descriptor.indexOf(')'))
                    + "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V";
                check(hookClass.methods().stream().anyMatch(m -> m.methodName().equalsString("peterutils$hideUnpossessed")
                    && m.methodType().equalsString(handler)), "visibility callback matches this Minecraft version's full argument list");
            }
        } catch (Exception error) { throw new AssertionError("Cannot verify Sven visibility hook", error); }
    }

    private static SvenTargetTracker.Chief chief(int id, double x, boolean stunned) {
        return new SvenTargetTracker.Chief(id, id == 1 ? SvenNames.Chief.RANGER : SvenNames.Chief.EXPLOSIVE,
            new SvenTargetTracker.Point(x, 0, 0), stunned);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
