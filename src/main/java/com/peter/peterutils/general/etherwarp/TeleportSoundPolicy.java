package com.peter.peterutils.general.etherwarp;

public final class TeleportSoundPolicy {
    private TeleportSoundPolicy() { }

    public static boolean shouldReplace(String soundId, boolean sneaking, boolean recentUse,
                                        boolean holdingAotv, boolean nearby, boolean relative) {
        boolean teleport = soundId.equals("minecraft:entity.enderman.teleport")
            || soundId.equals("minecraft:mob.endermen.portal");
        return teleport && !sneaking && (recentUse || holdingAotv)
            && (nearby || recentUse && relative);
    }
}
