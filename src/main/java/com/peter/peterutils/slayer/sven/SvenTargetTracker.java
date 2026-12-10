package com.peter.peterutils.slayer.sven;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Evidence selects a chief; the confirmed target lasts for its possession phase. */
final class SvenTargetTracker {
    record Point(double x, double y, double z) {
        boolean valid() { return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z); }
        double distance(Point other, boolean horizontal) {
            double dx = x - other.x, dy = horizontal ? 0 : y - other.y, dz = z - other.z;
            return dx * dx + dy * dy + dz * dz;
        }
    }
    record Chief(int id, SvenNames.Chief type, Point position, boolean stunned) { }

    private final Map<Integer, Double> evidence = new HashMap<>();
    private List<Chief> chiefs = List.of();
    private int bossId = -1;
    private int targetId = -1;
    private boolean possessing;

    void clear() {
        evidence.clear();
        chiefs = List.of();
        bossId = targetId = -1;
        possessing = false;
    }

    void update(int boss, boolean hidden, Point anchor, List<Chief> observed) {
        if (boss < 0) { clear(); return; }
        if (boss != bossId || hidden != possessing) clear();
        bossId = boss;
        possessing = hidden;
        chiefs = observed.stream().filter(chief -> !chief.stunned && chief.position.valid()).toList();
        evidence.keySet().removeIf(id -> chiefs.stream().noneMatch(chief -> chief.id == id));
        evidence.replaceAll((id, value) -> value * 0.8);
        if (!hidden) {
            evidence.clear();
            targetId = boss;
            return;
        }
        Chief nearest = nearest(anchor, true, 1.5);
        if (nearest != null) credit(nearest.id, 1);
        choose();
    }

    void soul(Point position) {
        if (!possessing) return;
        Chief nearest = nearest(position, false, 2);
        if (nearest != null) credit(nearest.id, 3.5);
        choose();
    }

    private Chief nearest(Point point, boolean horizontal, double radius) {
        if (point == null || !point.valid()) return null;
        Chief closest = null;
        double first = Double.POSITIVE_INFINITY, second = Double.POSITIVE_INFINITY;
        for (Chief chief : chiefs) {
            // Name tags float above the body; soul particles appear around its middle.
            double dy = point.y - chief.position.y;
            if (horizontal && (dy < -0.5 || dy > 5)) continue;
            Point body = horizontal ? chief.position : new Point(chief.position.x, chief.position.y + 0.5, chief.position.z);
            double distance = body.distance(point, horizontal);
            if (distance < first) { second = first; first = distance; closest = chief; }
            else if (distance < second) second = distance;
        }
        // Reject overlapping fights and stacked pups instead of using entity iteration order.
        return first <= radius * radius && Math.sqrt(second) - Math.sqrt(first) >= 0.35 ? closest : null;
    }

    private void credit(int id, double amount) {
        evidence.merge(id, amount, (old, added) -> Math.min(8, old + added));
    }

    private void choose() {
        // Quiet particle intervals do not end possession. Only phase changes,
        // an invalid chief or clear evidence of a different chief can release it.
        if (chiefs.stream().noneMatch(chief -> chief.id == targetId)) targetId = -1;
        int best = -1;
        double highest = 2.5;
        for (var entry : evidence.entrySet()) {
            if (entry.getValue() > highest) { best = entry.getKey(); highest = entry.getValue(); }
        }
        if (best < 0) return;
        if (targetId < 0 || best == targetId || highest >= evidence.getOrDefault(targetId, 0d) + 1.5) targetId = best;
    }

    int target() { return targetId; }
}
