package com.peter.peterutils.general.etherwarp;

public final class TeleportSoundChecks {
    public static void main(String[] args) {
        check(TeleportSoundPolicy.shouldReplace("minecraft:entity.enderman.teleport", false, true, true, true, false), "normal teleport");
        check(TeleportSoundPolicy.shouldReplace("minecraft:mob.endermen.portal", false, true, true, true, false), "legacy server sound");
        check(TeleportSoundPolicy.shouldReplace("minecraft:entity.enderman.teleport", false, false, true, true, false), "mod-triggered teleport without vanilla use");
        check(TeleportSoundPolicy.shouldReplace("minecraft:entity.enderman.teleport", false, true, false, true, false), "switched item after use");
        check(!TeleportSoundPolicy.shouldReplace("minecraft:entity.enderman.teleport", true, true, true, true, false), "sneaking teleport stays unchanged");
        check(!TeleportSoundPolicy.shouldReplace("minecraft:entity.ender_dragon.hurt", false, true, true, true, false), "etherwarp cue stays unchanged");
        check(!TeleportSoundPolicy.shouldReplace("minecraft:entity.enderman.teleport", false, false, false, true, false), "unrelated enderman");
        check(!TeleportSoundPolicy.shouldReplace("minecraft:entity.enderman.teleport", false, true, true, false, false), "distant unrelated cue");
        check(TeleportSoundPolicy.shouldReplace("minecraft:entity.enderman.teleport", false, true, true, false, true), "relative cue during use");
        System.out.println("AOTV sound checks passed.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
