package com.peter.peterutils.dungeons.starmob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.AABB;

/** Box geometry for the dedicated no-depth pipelines; never uses Minecraft's glow pass. */
public final class StarMobBoxes {
    private static final int[][] EDGES = {
        {0, 1}, {1, 3}, {3, 2}, {2, 0}, {4, 5}, {5, 7}, {7, 6}, {6, 4},
        {0, 4}, {1, 5}, {2, 6}, {3, 7}
    };
    private static final int[][] FACES = {
        {0, 2, 3, 1}, {4, 5, 7, 6}, {0, 1, 5, 4},
        {2, 6, 7, 3}, {0, 4, 6, 2}, {1, 3, 7, 5}
    };

    private StarMobBoxes() { }

    public static void outline(PoseStack.Pose pose, VertexConsumer vertices, AABB box, int color, float width) {
        for (int[] edge : EDGES) {
            int from = edge[0], to = edge[1];
            float dx = ((to & 1) - (from & 1));
            float dy = (((to >> 1) & 1) - ((from >> 1) & 1));
            float dz = (((to >> 2) & 1) - ((from >> 2) & 1));
            vertex(pose, vertices, box, from, color).setNormal(pose, dx, dy, dz).setLineWidth(width);
            vertex(pose, vertices, box, to, color).setNormal(pose, dx, dy, dz).setLineWidth(width);
        }
    }

    public static void fill(PoseStack.Pose pose, VertexConsumer vertices, AABB box, int color) {
        for (int[] face : FACES) {
            for (int corner : face) vertex(pose, vertices, box, corner, color);
        }
    }

    private static VertexConsumer vertex(PoseStack.Pose pose, VertexConsumer vertices, AABB box, int corner, int color) {
        return vertices.addVertex(pose.pose(),
            (float) ((corner & 1) == 0 ? box.minX : box.maxX),
            (float) ((corner & 2) == 0 ? box.minY : box.maxY),
            (float) ((corner & 4) == 0 ? box.minZ : box.maxZ)).setColor(color);
    }
}
