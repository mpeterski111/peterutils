package com.peter.peterutils;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Screen and HUD access for the selected Minecraft build target. */
public final class MinecraftGuiAccess {
    public static final String HUD_CLASS = "net.minecraft.client.gui.Gui";

    private MinecraftGuiAccess() { }

    public static Screen screen(Minecraft client) { return client.screen; }

    public static void setScreen(Minecraft client, Screen screen) { client.setScreen(screen); }

    public static boolean hudHidden(Minecraft client) { return client.options.hideGui; }

    public static ChatComponent chat(Minecraft client) { return client.gui.getChat(); }

    public static void showOverlay(Minecraft client, Component message) {
        client.gui.setOverlayMessage(message, false);
    }
}
