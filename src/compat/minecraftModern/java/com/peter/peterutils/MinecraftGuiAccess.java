package com.peter.peterutils;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Screen and HUD access for the selected Minecraft build target. */
public final class MinecraftGuiAccess {
    public static final String HUD_CLASS = "net.minecraft.client.gui.Hud";

    private MinecraftGuiAccess() { }

    public static Screen screen(Minecraft client) { return client.gui.screen(); }

    public static void setScreen(Minecraft client, Screen screen) { client.gui.setScreen(screen); }

    public static boolean hudHidden(Minecraft client) { return client.gui.hud.isHidden(); }

    public static ChatComponent chat(Minecraft client) { return client.gui.hud.getChat(); }

    public static void showOverlay(Minecraft client, Component message) {
        client.gui.hud.setOverlayMessage(message, false);
    }
}
