package com.peter.peterutils.dungeons.highlight;

/** Room-local coordinates pivot around the centre of the blue roof corner block. */
public final class HighlightGeometry {
    private HighlightGeometry() { }

    public record Bounds(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        public boolean valid() {
            return Double.isFinite(minX) && Double.isFinite(minY) && Double.isFinite(minZ)
                && Double.isFinite(maxX) && Double.isFinite(maxY) && Double.isFinite(maxZ)
                && minX < maxX && minY < maxY && minZ < maxZ;
        }

        public boolean contains(double x, double y, double z) {
            return x >= minX && x < maxX && y >= minY && y < maxY && z >= minZ && z < maxZ;
        }

        public boolean containsCamera(double x, double y, double z) {
            double margin = 0.05;
            return x >= minX - margin && x <= maxX + margin && y >= minY - margin && y <= maxY + margin
                && z >= minZ - margin && z <= maxZ + margin;
        }

        public static Bounds block(int x, int y, int z) {
            return new Bounds(x, y, z, x + 1, y + 1, z + 1);
        }
    }

    public record Frame(int anchorX, int anchorZ, int turns) {
        public Bounds local(Bounds world) { return transform(world, false); }
        public Bounds world(Bounds local) { return transform(local, true); }

        private Bounds transform(Bounds box, boolean toWorld) {
            double minX = Double.POSITIVE_INFINITY, minZ = Double.POSITIVE_INFINITY;
            double maxX = Double.NEGATIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
            double px = anchorX + 0.5, pz = anchorZ + 0.5;
            int rotation = Math.floorMod(toWorld ? turns : -turns, 4);
            for (double x : new double[]{box.minX, box.maxX}) {
                for (double z : new double[]{box.minZ, box.maxZ}) {
                    double rx = toWorld ? x : x - px;
                    double rz = toWorld ? z : z - pz;
                    for (int turn = 0; turn < rotation; turn++) {
                        double previous = rx;
                        rx = -rz;
                        rz = previous;
                    }
                    if (toWorld) { rx += px; rz += pz; }
                    minX = Math.min(minX, rx); maxX = Math.max(maxX, rx);
                    minZ = Math.min(minZ, rz); maxZ = Math.max(maxZ, rz);
                }
            }
            return new Bounds(minX, box.minY, minZ, maxX, box.maxY, maxZ);
        }
    }
}
