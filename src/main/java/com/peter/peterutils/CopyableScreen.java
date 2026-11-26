package com.peter.peterutils;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Clipboard support for the auxiliary PeterUtils editors. */
public abstract class CopyableScreen extends Screen {
    private long copiedUntil;

    protected CopyableScreen(Component title) { super(title); }

    protected final boolean copyText(String text) {
        minecraft.keyboardHandler.setClipboard(text.replaceAll("(?i)§[0-9a-fk-or]", ""));
        copiedUntil = System.nanoTime() + 1_200_000_000L;
        return true;
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (MinecraftVersionCompat.portableMouseButton(event.button()) == 1) {
            for (var child : children()) {
                if (child instanceof AbstractWidget widget && widget.isMouseOver(event.x(), event.y())) {
                    if (widget instanceof EditBox edit) {
                        String selected = edit.getHighlighted();
                        return copyText(selected.isEmpty() ? edit.getValue() : selected);
                    }
                    return copyText(widget.getMessage().getString());
                }
            }
            if (event.y() < 32) return copyText(getTitle().getString());
            return false;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        if (System.nanoTime() < copiedUntil) {
            graphics.fill(width / 2 - 30, height - 22, width / 2 + 30, height - 6, 0xF015151B);
            graphics.centeredText(font, "Copied", width / 2, height - 18, 0xFFEDEDF2);
        }
    }
}
