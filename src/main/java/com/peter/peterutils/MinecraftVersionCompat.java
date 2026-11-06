package com.peter.peterutils;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Bridges the small binary API break between Minecraft 26.2 and 26.3. */
public final class MinecraftVersionCompat {
    private static final Method KEY_DOWN = findKeyDown();
    private static final Method SWING = findSwing();
    private static final Object DEFAULT_SWING = findDefaultSwing();

    private MinecraftVersionCompat() {}

    public static boolean isKeyDown(Minecraft client, int keyCode) {
        if (keyCode < 0 || KEY_DOWN == null) return false;
        try {
            if (KEY_DOWN.getParameterCount() == 1) {
                return (boolean) KEY_DOWN.invoke(null, keyCode);
            }
            return (boolean) KEY_DOWN.invoke(null, client.getWindow(), keyCode);
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }

    public static void swingMainHand(LocalPlayer player) {
        if (player == null || SWING == null) return;
        try {
            if (SWING.getParameterCount() == 1) {
                SWING.invoke(player, InteractionHand.MAIN_HAND);
            } else {
                SWING.invoke(player, InteractionHand.MAIN_HAND, DEFAULT_SWING, false);
            }
        } catch (ReflectiveOperationException ignored) {
            // A cosmetic hand animation must never interrupt the gameplay action.
        }
    }

    private static Method findKeyDown() {
        try {
            return InputConstants.class.getMethod("isKeyDown", int.class);
        } catch (NoSuchMethodException ignored) {
            try {
                return InputConstants.class.getMethod("isKeyDown",
                    com.mojang.blaze3d.platform.Window.class, int.class);
            } catch (NoSuchMethodException missing) {
                return null;
            }
        }
    }

    private static Method findSwing() {
        try {
            Class<?> animation = Class.forName("net.minecraft.world.item.component.SwingAnimation");
            return LocalPlayer.class.getMethod("swing", InteractionHand.class, animation, boolean.class);
        } catch (ReflectiveOperationException ignored) {
            try {
                return LocalPlayer.class.getMethod("swing", InteractionHand.class);
            } catch (NoSuchMethodException missing) {
                return null;
            }
        }
    }

    private static Object findDefaultSwing() {
        if (SWING == null || SWING.getParameterCount() == 1) return null;
        try {
            Class<?> animation = SWING.getParameterTypes()[1];
            Field defaultField = animation.getField("DEFAULT");
            return defaultField.get(null);
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }
}
