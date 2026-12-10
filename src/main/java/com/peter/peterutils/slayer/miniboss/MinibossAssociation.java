package com.peter.peterutils.slayer.miniboss;

import java.util.List;

/** Select an unambiguous body underneath a floating tag, never the tag itself. */
final class MinibossAssociation {
    record Body(int id, double x, double y, double z, double height) { }

    private MinibossAssociation() { }

    static int body(double x, double y, double z, List<Body> bodies) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) return -1;
        int selected = -1;
        double best = Double.POSITIVE_INFINITY, second = Double.POSITIVE_INFINITY;
        for (Body body : bodies) {
            double dx = x - body.x, dz = z - body.z, dy = y - body.y;
            if (!Double.isFinite(dx + dz + dy + body.height) || dy < -0.25 || dy > body.height + 2.5) continue;
            double horizontal = dx * dx + dz * dz;
            if (horizontal > 1) continue;
            double score = horizontal + Math.pow(dy - body.height, 2) * 0.04;
            if (score < best) { second = best; best = score; selected = body.id; }
            else if (score < second) second = score;
        }
        return second - best > 0.04 ? selected : -1;
    }
}
