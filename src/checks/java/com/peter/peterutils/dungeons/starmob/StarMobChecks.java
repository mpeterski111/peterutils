package com.peter.peterutils.dungeons.starmob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

public final class StarMobChecks {
    public static void main(String[] args) {
        layout();
        check(StarMobNames.classify(null) == null, "ignore unnamed entities");
        check(StarMobNames.classify(Component.literal("Zombie")) == null, "ignore unstarred names");
        check(StarMobNames.classify(Component.literal("✯ Zombie")) == null, "ignore white decorative stars");
        check(StarMobNames.classify(star("Zombie")) == StarMobNames.Kind.STAR, "ordinary starred mob");
        check(StarMobNames.classify(star("Withermancer")) == StarMobNames.Kind.TANK, "tank category");
        check(StarMobNames.classify(star("Lost Adventurer")) == StarMobNames.Kind.MINI, "miniboss category");
        check(StarMobNames.classify(star("Fel")) == StarMobNames.Kind.FEL, "fel category");
        check(StarMobNames.classify(Component.literal("✯ Zombie").withStyle(ChatFormatting.GOLD))
            == StarMobNames.Kind.STAR, "root-level star styles");
        check(StarMobNames.classify(Component.empty().append(Component.empty().append(star("Zombie"))))
            == StarMobNames.Kind.STAR, "nested star styles");
        check(StarMobNames.bodyId(100, "✯ Zombie") == 99, "normal name-tag offset");
        check(StarMobNames.bodyId(100, "✯ Withermancer") == 97, "Withermancer name-tag offset");

        List<float[]> points = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        int[] widths = {0};
        VertexConsumer recorder = (VertexConsumer) Proxy.newProxyInstance(
            VertexConsumer.class.getClassLoader(), new Class<?>[]{VertexConsumer.class}, (proxy, method, values) -> {
                if (method.getName().equals("addVertex") && values.length == 4) {
                    points.add(new float[]{(float) values[1], (float) values[2], (float) values[3]});
                }
                if (method.getName().equals("setColor") && values.length == 1) colors.add((int) values[0]);
                if (method.getName().equals("setLineWidth")) {
                    check((float) values[0] == 3f, "configured outline width");
                    widths[0]++;
                }
                return method.getReturnType() == VertexConsumer.class ? proxy : null;
            });
        AABB box = new AABB(-1, -2, -3, 1, 2, 3);
        StarMobBoxes.outline(new PoseStack().last(), recorder, box, 0xFF00FF00, 3);
        check(points.size() == 24 && widths[0] == 24, "twelve box edges, without entity glow");
        for (int i = 0; i < points.size(); i += 2) {
            int differences = 0;
            for (int axis = 0; axis < 3; axis++) if (points.get(i)[axis] != points.get(i + 1)[axis]) differences++;
            check(differences == 1, "outline has edges rather than diagonals");
        }
        points.clear();
        colors.clear();
        StarMobBoxes.fill(new PoseStack().last(), recorder, box, 0x4000FF00);
        check(points.size() == 24, "six filled faces");
        check(colors.stream().allMatch(color -> color == 0x4000FF00), "fill preserves configured transparency");
        points.clear();
        colors.clear();
        AABB facing = new AABB(2, 3, 4, 3, 5, 6);
        StarMobBoxes.fillVisible(new PoseStack().last(), recorder, facing, 0x4000FF00);
        check(points.size() == 12, "only three camera-facing surfaces, without back-face alpha buildup");
        for (int i = 0; i < 4; i++) check(points.get(i)[2] == 4, "near Z surface");
        for (int i = 4; i < 8; i++) check(points.get(i)[1] == 3, "near Y surface");
        for (int i = 8; i < 12; i++) check(points.get(i)[0] == 2, "near X surface");
        check(colors.stream().allMatch(color -> color == 0x4000FF00), "single-surface opacity remains exact");
        points.clear();
        StarMobBoxes.fillVisible(new PoseStack().last(), recorder, new AABB(-3, -5, -6, -2, -3, -4), 0x4000FF00);
        check(points.size() == 12, "opposite viewing direction also has three near surfaces");
        for (int i = 0; i < 4; i++) check(points.get(i)[2] == -4, "opposite near Z surface");
        for (int i = 4; i < 8; i++) check(points.get(i)[1] == -3, "opposite near Y surface");
        for (int i = 8; i < 12; i++) check(points.get(i)[0] == -2, "opposite near X surface");
        points.clear();
        StarMobBoxes.fillVisible(new PoseStack().last(), recorder, new AABB(-1, -1, 4, 1, 1, 6), 0x4000FF00);
        check(points.size() == 4, "straight-on view draws one surface");
        points.clear();
        StarMobBoxes.fillVisible(new PoseStack().last(), recorder, box, 0x4000FF00);
        check(points.isEmpty(), "inside a box cannot fill the entire camera");
        StarMobBoxes.fillVisible(new PoseStack().last(), recorder, facing, 0x0000FF00);
        check(points.isEmpty(), "zero-opacity fill emits no geometry");
        System.out.println("Star Mob ESP detection and geometry checks passed.");
    }

    private static void layout() {
        AABB scaled = new AABB(9, 20.2, 29, 11, 24.2, 31);
        Vec3 current = new Vec3(10, 20, 30);
        Vec3 interpolated = new Vec3(9.5, 19, 28);
        Vec3 camera = new Vec3(8, 18, 25);
        AABB box = StarMobLayout.box(scaled, current, interpolated, camera);
        close(box.getXsize(), 2.04, "runtime scaled width is retained");
        close(box.getYsize(), 4.04, "runtime scaled height is retained");
        close(box.minY, 1.18, "custom vertical offset survives interpolation");
        close(box.getCenter().x, 1.5, "interpolated X relative to camera");
        close(box.getCenter().z, 3, "interpolated Z relative to camera");
        AABB later = StarMobLayout.box(scaled, current, new Vec3(9.75, 19.5, 29), camera);
        close(later.getCenter().x - box.getCenter().x, 0.25, "movement follows each partial frame");
        close(later.getCenter().z - box.getCenter().z, 1, "movement does not wait for target scans");
        check(StarMobLayout.box(scaled, current, new Vec3(Double.NaN, 0, 0), camera) == null, "invalid motion ignored");
        check(StarMobLayout.box(new AABB(0, 0, 0, 0, 1, 1), current, current, camera) == null, "zero-width box ignored");
        check(StarMobLayout.tagFits(new Vec3(10, 25, 30), scaled), "tag directly above scaled body");
        check(!StarMobLayout.tagFits(new Vec3(100, 25, 30), scaled), "wrong ID at distant body rejected");
        check(!StarMobLayout.tagFits(new Vec3(10, 40, 30), scaled), "wrong ID at different elevation rejected");
        var body = new StarMobLayout.Body(9, scaled);
        check(StarMobLayout.nearestBody(new Vec3(10, 25, 30), List.of(body)) == 9, "spatial fallback handles shifted entity IDs");
        check(StarMobLayout.nearestBody(new Vec3(10, 25, 30), List.of(body,
            new StarMobLayout.Body(10, scaled.move(0.05, 0, 0)))) == -1, "overlapping bodies do not get arbitrary highlights");
        check(StarMobLayout.nearestBody(new Vec3(10, 25, 30), List.of()) == -1, "unloaded body has no fallback");
    }

    private static void close(double actual, double expected, String message) {
        check(Math.abs(actual - expected) < 0.000001, message);
    }

    private static Component star(String mob) {
        return Component.empty().append(Component.literal("✯ ").withStyle(ChatFormatting.GOLD))
            .append(Component.literal(mob).withStyle(ChatFormatting.RED));
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
