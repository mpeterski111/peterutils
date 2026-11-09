package com.peter.peterutils.f7.dragons;

import java.util.EnumMap;

/** Tracks independent warning bursts for the five M7 dragon statues. */
final class DragonSpawnClock {
    private static final int QUIET_TICKS = 20;

    enum Dragon {
        RED("Red", 0xFFFF5555, 24, 30, 56, 62),
        ORANGE("Orange", 0xFFFFAA00, 82, 88, 53, 59),
        GREEN("Green", 0xFF55FF55, 23, 29, 91, 97),
        BLUE("Blue", 0xFF55FFFF, 82, 88, 91, 97),
        PURPLE("Purple", 0xFFFF55FF, 53, 59, 122, 128);

        final String label;
        final int color;
        final int minX, maxX, minZ, maxZ;

        Dragon(String label, int color, int minX, int maxX, int minZ, int maxZ) {
            this.label = label;
            this.color = color;
            this.minX = minX;
            this.maxX = maxX;
            this.minZ = minZ;
            this.maxZ = maxZ;
        }

        static Dragon fromCue(double x, double z) {
            if (x % 1 != 0 || z % 1 != 0) return null;
            for (Dragon dragon : values()) {
                if (x >= dragon.minX && x <= dragon.maxX && z >= dragon.minZ && z <= dragon.maxZ) return dragon;
            }
            return null;
        }

        static Dragon fromSpawn(double x, double z) {
            for (Dragon dragon : values()) {
                if (x >= dragon.minX - 14 && x <= dragon.maxX + 14
                    && z >= dragon.minZ - 14 && z <= dragon.maxZ + 14) return dragon;
            }
            return null;
        }
    }

    private final EnumMap<Dragon, Long> deadlines = new EnumMap<>(Dragon.class);
    private final EnumMap<Dragon, Long> lastCues = new EnumMap<>(Dragon.class);
    private long tick;

    void cue(Dragon dragon, int delayTicks) {
        Long previousCue = lastCues.put(dragon, tick);
        if (remaining(dragon) == 0 && (previousCue == null || tick - previousCue > QUIET_TICKS)) {
            deadlines.put(dragon, tick + delayTicks);
        }
    }

    void spawned(Dragon dragon) {
        deadlines.remove(dragon);
        lastCues.put(dragon, tick);
    }

    int remaining(Dragon dragon) {
        return (int) Math.max(0, deadlines.getOrDefault(dragon, tick) - tick);
    }

    void tick() { tick++; }

    void reset() {
        tick = 0;
        deadlines.clear();
        lastCues.clear();
    }
}
