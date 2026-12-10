package com.peter.peterutils.dungeons.starmob;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

final class StarMobLayout {
    record Body(int id, AABB bounds) { }
    private static final double PADDING = 0.02;

    private StarMobLayout() { }

    /** Preserve scaled hitboxes and custom offsets while following interpolated movement. */
    static AABB box(AABB bounds, Vec3 current, Vec3 interpolated, Vec3 camera) {
        if (!valid(bounds) || !finite(current) || !finite(interpolated) || !finite(camera)) return null;
        AABB result = bounds.move(interpolated.x - current.x - camera.x,
            interpolated.y - current.y - camera.y, interpolated.z - current.z - camera.z).inflate(PADDING);
        return valid(result) ? result : null;
    }

    static boolean tagFits(Vec3 tag, AABB bounds) {
        if (!finite(tag) || !valid(bounds)) return false;
        var center = bounds.getCenter();
        return Math.abs(tag.x - center.x) <= Math.max(0.85, bounds.getXsize() / 2 + 0.35)
            && Math.abs(tag.z - center.z) <= Math.max(0.85, bounds.getZsize() / 2 + 0.35)
            && tag.y >= bounds.minY - 0.25 && tag.y <= bounds.maxY + 3;
    }

    static int nearestBody(Vec3 tag, List<Body> bodies) {
        int selected = -1;
        double best = Double.POSITIVE_INFINITY, second = Double.POSITIVE_INFINITY;
        for (Body body : bodies) {
            if (!tagFits(tag, body.bounds)) continue;
            var center = body.bounds.getCenter();
            double dx = tag.x - center.x, dz = tag.z - center.z, dy = tag.y - body.bounds.maxY;
            double score = dx * dx + dz * dz + dy * dy * 0.02;
            if (score < best) { second = best; best = score; selected = body.id; }
            else if (score < second) second = score;
        }
        return second - best > 0.04 ? selected : -1;
    }

    private static boolean finite(Vec3 point) {
        return point != null && Double.isFinite(point.x) && Double.isFinite(point.y) && Double.isFinite(point.z);
    }

    private static boolean valid(AABB box) {
        return box != null && Double.isFinite(box.minX) && Double.isFinite(box.minY) && Double.isFinite(box.minZ)
            && Double.isFinite(box.maxX) && Double.isFinite(box.maxY) && Double.isFinite(box.maxZ)
            && box.getXsize() > 0 && box.getYsize() > 0 && box.getZsize() > 0;
    }
}
