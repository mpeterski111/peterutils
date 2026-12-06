package com.peter.peterutils.dungeons.starmob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

public final class StarMobChecks {
    public static void main(String[] args) {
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
        System.out.println("Star Mob ESP detection and geometry checks passed.");
    }

    private static Component star(String mob) {
        return Component.empty().append(Component.literal("✯ ").withStyle(ChatFormatting.GOLD))
            .append(Component.literal(mob).withStyle(ChatFormatting.RED));
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
