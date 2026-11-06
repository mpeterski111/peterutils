package com.peter.peterutils.dungeons.fastleap;

import com.peter.peterutils.MinecraftGuiAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Keeps a screen active while the server menu loads, without drawing a GUI or background. */
final class HiddenLeapScreen extends Screen {
    HiddenLeapScreen() { super(Component.literal("FastLeap")); }

    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) { }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) client.player.closeContainer();
        MinecraftGuiAccess.setScreen(client, null);
    }
}
