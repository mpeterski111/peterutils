package com.peter.peterutils.f7.dragons;

import java.util.EnumMap;

/** Tracks independent warning bursts for the five M7 dragon statues. */
final class DragonSpawnClock {
    private static final int SPAWN_TICKS = 100;

    enum Dragon {
        RED("Red", 0xFFFF5555, 24, 30, 56, 62, 27, 59, 14.5, 39.5, 45.5, 70.5),
        ORANGE("Orange", 0xFFFFAA00, 82, 88, 53, 59, 85, 56, 72, 102, 47, 77),
        GREEN("Green", 0xFF55FF55, 23, 29, 91, 97, 27, 94, 7, 37, 80, 110),
        BLUE("Blue", 0xFF55FFFF, 82, 88, 91, 97, 84, 94, 71.5, 96.5, 82.5, 107.5),
        PURPLE("Purple", 0xFFAA00AA, 53, 59, 122, 128, 56, 125, 45.5, 68.5, 113.5, 136.5);

        final String label;
        final int color;
        final int minX, maxX, minZ, maxZ;
        final int spawnX, spawnZ;
        final double boxMinX, boxMaxX, boxMinZ, boxMaxZ;

        Dragon(String label, int color, int minX, int maxX, int minZ, int maxZ,
               int spawnX, int spawnZ, double boxMinX, double boxMaxX, double boxMinZ, double boxMaxZ) {
            this.label = label;
            this.color = color;
            this.minX = minX;
            this.maxX = maxX;
            this.minZ = minZ;
            this.maxZ = maxZ;
            this.spawnX = spawnX;
            this.spawnZ = spawnZ;
            this.boxMinX = boxMinX;
            this.boxMaxX = boxMaxX;
            this.boxMinZ = boxMinZ;
            this.boxMaxZ = boxMaxZ;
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
                if (dragon.containsSpawn(x, z)) return dragon;
            }
            return null;
        }

        boolean containsSpawn(double x, double z) {
            return x >= boxMinX && x <= boxMaxX && z >= boxMinZ && z <= boxMaxZ;
        }
    }

    private final EnumMap<Dragon, Integer> warnings = new EnumMap<>(Dragon.class);
    private Dragon priorityDragon;

    void cue(Dragon dragon) {
        warnings.putIfAbsent(dragon, SPAWN_TICKS);
        selectPriority();
    }

    void cueAt(double x, double z) {
        Dragon dragon = Dragon.fromCue(x, z);
        if (dragon != null) warnings.putIfAbsent(dragon, SPAWN_TICKS);
        // Noamm considers existing spawning dragons even when this valid particle is outside their range.
        selectPriority();
    }

    private void selectPriority() {
        int earliest = Integer.MAX_VALUE;
        for (var entry : warnings.entrySet()) {
            if (entry.getValue() < earliest) {
                earliest = entry.getValue();
                priorityDragon = entry.getKey();
            }
        }
    }

    void spawned(Dragon dragon) {
        warnings.remove(dragon);
        // Noamm retains the priority reference on setAlive; the HUD hides because it is no longer spawning.
    }

    void spawned(double x, double z) {
        for (Dragon dragon : Dragon.values()) {
            if (warnings.containsKey(dragon) && dragon.containsSpawn(x, z)) {
                spawned(dragon);
                return;
            }
        }
    }

    int remaining(Dragon dragon) { return Math.max(0, warnings.getOrDefault(dragon, 0)); }

    Dragon nextDragon() {
        return priorityDragon != null && remaining(priorityDragon) > 0 ? priorityDragon : null;
    }

    void tick() {
        warnings.replaceAll((dragon, remaining) -> remaining - 1);
        warnings.entrySet().removeIf(entry -> entry.getValue() <= -20);
        if (priorityDragon != null && !warnings.containsKey(priorityDragon)) priorityDragon = null;
    }

    void reset() {
        warnings.clear();
        priorityDragon = null;
    }
}
