package com.peter.peterutils.general.notifications;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.PeterUtilsHudScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Small right-edge notifications for gameplay keybind toggles. */
public final class ToggleNotifications {
    private static final NotificationQueue QUEUE = new NotificationQueue(System::nanoTime);

    private ToggleNotifications() { }

    public static void register() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> QUEUE.clear());
    }

    public static void toggle(String module, boolean enabled) {
        QUEUE.toggle(module, enabled);
    }

    public static void render(GuiGraphicsExtractor graphics, Minecraft client) {
        if (client.player == null || MinecraftGuiAccess.hudHidden(client)
            || MinecraftGuiAccess.screen(client) instanceof PeterUtilsHudScreen) return;

        int margin = 6;
        int maxWidth = Math.min(200, graphics.guiWidth() - margin * 2);
        int height = client.font.lineHeight + 8;
        if (maxWidth < 80) return;
        int index = 0;
        for (var entry : QUEUE.visible().reversed()) {
            String state = entry.enabled() ? "enabled" : "disabled";
            int width = Math.min(maxWidth, client.font.width(entry.module()) + client.font.width(state) + 42);
            int x = graphics.guiWidth() - margin - width;
            int y = graphics.guiHeight() - margin - height - index++ * (height + 4);
            if (y < margin) break;
            int color = entry.enabled() ? 0xFF8EE6A8 : 0xFFFF7777;
            int stateWidth = client.font.width(state);
            String name = client.font.plainSubstrByWidth(entry.module(), Math.max(0, width - stateWidth - 42));
            int textY = y + (height - client.font.lineHeight) / 2;
            int stateX = x + width - stateWidth - 14;
            // Whole-pixel text avoids the softness from scaling the font down.
            graphics.fill(x, y, x + width, y + height, 0xFF30333C);
            graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xF2181A20);
            graphics.fill(x + 1, y + 1, x + 3, y + height - 1, color);
            graphics.fill(stateX - 5, textY - 2, x + width - 9, textY + client.font.lineHeight + 2,
                entry.enabled() ? 0xFF24392E : 0xFF3D282C);
            graphics.text(client.font, name, x + 9, textY, 0xFFF1F1F4, false);
            graphics.text(client.font, state, stateX, textY, color, false);
        }
    }
}
