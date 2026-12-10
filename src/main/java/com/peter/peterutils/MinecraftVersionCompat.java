package com.peter.peterutils;

import com.carnage.modernui.input.Keybinds;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.BitSet;

/** Bridges the small binary API break between Minecraft 26.2 and 26.3. */
public final class MinecraftVersionCompat {
    private static final Method KEY_DOWN = findKeyDown();
    private static final Method MOUSE_DOWN = findMouseDown();
    private static boolean mousePollErrorLogged;
    private static final Method SWING = findSwing();
    private static final Object DEFAULT_SWING = findDefaultSwing();
    private static final int LEFT_MOUSE = InputConstants.getKey("key.mouse.left").getValue();
    private static final int RIGHT_MOUSE = InputConstants.getKey("key.mouse.right").getValue();
    private static final int MIDDLE_MOUSE = InputConstants.getKey("key.mouse.middle").getValue();
    private static final BitSet PRESSED_MOUSE_BUTTONS = new BitSet();

    private MinecraftVersionCompat() {}

    /** Reads the window system instead of remembered or simulated button events. */
    public static boolean isMouseButtonDown(Minecraft client, int button) {
        if (!client.isWindowActive() || MOUSE_DOWN == null || button < 0 || button > 31) return false;
        try {
            if (KEY_DOWN != null && KEY_DOWN.getParameterCount() == 1) {
                int buttons = (int) MOUSE_DOWN.invoke(null, 0L, 0L);
                return button > 0 && (buttons & (1 << (button - 1))) != 0;
            }
            return (int) MOUSE_DOWN.invoke(null, client.getWindow().handle(), button) == 1;
        } catch (ReflectiveOperationException | LinkageError error) {
            if (!mousePollErrorLogged) {
                mousePollErrorLogged = true;
                System.getLogger("PeterUtils").log(System.Logger.Level.ERROR, "Cannot poll the physical mouse button", error);
            }
            return false;
        }
    }

    private static Method findMouseDown() {
        try {
            if (KEY_DOWN != null && KEY_DOWN.getParameterCount() == 1) {
                return Class.forName("org.lwjgl.sdl.SDLMouse", false, MinecraftVersionCompat.class.getClassLoader())
                    .getMethod("nSDL_GetMouseState", long.class, long.class);
            }
            return Class.forName("org.lwjgl.glfw.GLFW", false, MinecraftVersionCompat.class.getClassLoader())
                .getMethod("glfwGetMouseButton", long.class, int.class);
        } catch (ReflectiveOperationException missing) {
            return null;
        }
    }

    public static boolean isKeyDown(Minecraft client, int keyCode) {
        if (keyCode <= Keybinds.mouse(0)) {
            return client.isWindowActive() && PRESSED_MOUSE_BUTTONS.get(Keybinds.mouseButton(keyCode));
        }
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

    public static int portableMouseButton(int button) {
        if (button == LEFT_MOUSE) return 0;
        if (button == RIGHT_MOUSE) return 1;
        if (button == MIDDLE_MOUSE) return 2;
        return button - LEFT_MOUSE;
    }

    public static boolean isMouseBindingDown(Minecraft client, int keyCode) {
        int button = Keybinds.mouseButton(keyCode);
        if (button < 0 || button >= 32) return false;
        int nativeButton = switch (button) {
            case 0 -> LEFT_MOUSE;
            case 1 -> RIGHT_MOUSE;
            case 2 -> MIDDLE_MOUSE;
            default -> button + LEFT_MOUSE;
        };
        return isMouseButtonDown(client, nativeButton);
    }

    public static void trackMouseButton(int button, boolean pressed) {
        int portableButton = portableMouseButton(button);
        if (portableButton >= 0) PRESSED_MOUSE_BUTTONS.set(portableButton, pressed);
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
