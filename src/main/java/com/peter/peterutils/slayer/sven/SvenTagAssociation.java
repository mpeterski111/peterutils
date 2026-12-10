package com.peter.peterutils.slayer.sven;

import java.util.List;

/** Keep the invisible boss out of chief/body matching: it follows the possessed pup. */
final class SvenTagAssociation {
    record Body(int id, SvenTargetTracker.Point position) { }

    private SvenTagAssociation() { }

    static int body(SvenTargetTracker.Point tag, List<Body> bodies, int excludedId) {
        if (tag == null || !tag.valid()) return -1;
        int nearest = -1;
        double best = Double.POSITIVE_INFINITY, second = Double.POSITIVE_INFINITY;
        for (Body body : bodies) {
            if (body.id == excludedId || !body.position.valid()) continue;
            double dy = tag.y() - body.position.y();
            double distance = tag.distance(body.position, true);
            if (dy <= 0.15 || dy >= 4 || distance >= 0.9 * 0.9) continue;
            if (distance < best) { second = best; best = distance; nearest = body.id; }
            else if (distance < second) second = distance;
        }
        return second - best > 0.04 ? nearest : -1;
    }
}
