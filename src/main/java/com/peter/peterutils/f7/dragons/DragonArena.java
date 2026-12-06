package com.peter.peterutils.f7.dragons;

import java.util.regex.Pattern;

/** Noamm's floor-seven boss bounds and Y-based phase detection. */
final class DragonArena {
    private static final Pattern FLOOR_SEVEN = Pattern.compile("The\\s+Catacombs\\s*\\([FM]7\\)", Pattern.CASE_INSENSITIVE);
    private boolean floorSeven;

    void observeLocation(String text) {
        String plain = text.replaceAll("§.", "");
        if (!plain.contains("Queue") && FLOOR_SEVEN.matcher(plain).find()) floorSeven = true;
    }

    boolean inPhase(double x, double y, double z) {
        return inArena(x, z) && y >= 0 && y <= 45;
    }

    boolean inArena(double x, double z) {
        return floorSeven && x >= -8 && x < 134 && z >= -8 && z < 147;
    }

    void reset() { floorSeven = false; }
}
