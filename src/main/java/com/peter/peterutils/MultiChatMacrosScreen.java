package com.peter.peterutils;

import com.mojang.blaze3d.platform.InputConstants;
import com.peter.peterutils.general.commandkeybind.CommandKeybindConfig;
import com.peter.peterutils.general.commandkeybind.MacroBinding;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class MultiChatMacrosScreen extends CopyableScreen {
    private static final int PER_PAGE = 5;
    private final CommandKeybindConfig config = CommandKeybindConfig.get();
    private int page;
    private CommandKeybindConfig.Macro rebinding;

    private final Screen parent;

    public MultiChatMacrosScreen() { this(null); }

    public MultiChatMacrosScreen(Screen parent) {
        super(Component.literal("Chat Macros"));
        this.parent = parent;
    }

    @Override protected void init() {
        int panelWidth = Math.min(360, width - 24);
        int left = (width - panelWidth) / 2;
        int top = 38;
        int pages = Math.max(1, (config.macros.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        int start = page * PER_PAGE;
        int end = Math.min(config.macros.size(), start + PER_PAGE);

        for (int i = start; i < end; i++) {
            CommandKeybindConfig.Macro macro = config.macros.get(i);
            int y = top + (i - start) * 34;
            EditBox command = new EditBox(font, left, y, panelWidth - 116, 20, Component.literal("Command"));
            command.setMaxLength(256);
            command.setValue(macro.command);
            command.setHint(Component.literal("/command arguments"));
            command.setResponder(value -> { macro.command = value; config.save(); });
            addRenderableWidget(command);
            addRenderableWidget(new MacroButton(left + panelWidth - 110, y, 82, 20,
                keyLabel(macro), () -> { rebinding = macro; rebuildWidgets(); }));
            addRenderableWidget(new MacroButton(left + panelWidth - 24, y, 24, 20, "X", () -> {
                config.macros.remove(macro);
                config.save();
                rebuildWidgets();
            }));
        }

        int controlsY = Math.min(height - 28, top + PER_PAGE * 34 + 4);
        addRenderableWidget(new MacroButton(left, controlsY, 70, 20, "+ Add", () -> {
            config.macros.add(new CommandKeybindConfig.Macro());
            page = (config.macros.size() - 1) / PER_PAGE;
            config.save();
            rebuildWidgets();
        }));
        addRenderableWidget(new MacroButton(left + 76, controlsY, 80, 20,
            config.enabled ? "Enabled" : "Disabled", () -> {
                config.enabled = !config.enabled;
                config.save();
                rebuildWidgets();
            }));
        addRenderableWidget(new MacroButton(left + panelWidth - 70, controlsY, 70, 20, "Done", this::onClose));
        if (pages > 1) {
            addRenderableWidget(new MacroButton(left + panelWidth - 150, controlsY, 32, 20, "<", () -> {
                if (page > 0) page--;
                rebuildWidgets();
            }));
            addRenderableWidget(new MacroButton(left + panelWidth - 112, controlsY, 32, 20, ">", () -> {
                if (page + 1 < pages) page++;
                rebuildWidgets();
            }));
        }
    }

    private String keyLabel(CommandKeybindConfig.Macro macro) {
        if (rebinding == macro) return "Key / mouse";
        return MacroBinding.label(macro.keyCode,
            code -> InputConstants.getKey(new KeyEvent(code, 0, 0)).getDisplayName().getString());
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (rebinding != null) {
            rebinding.keyCode = MacroBinding.mouse(MinecraftVersionCompat.portableMouseButton(event.button()));
            config.save();
            rebinding = null;
            rebuildWidgets();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override public boolean keyPressed(KeyEvent event) {
        if (rebinding != null) {
            rebinding.keyCode = event.isEscape() ? -1 : event.key();
            config.save();
            rebinding = null;
            rebuildWidgets();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0xD0101014);
        graphics.centeredText(font, title, width / 2, 12, 0xFFFFFFFF);
        int pages = Math.max(1, (config.macros.size() + PER_PAGE - 1) / PER_PAGE);
        String subtitle = config.macros.isEmpty() ? "No macros yet - click + Add" : "Page " + (page + 1) + "/" + pages;
        graphics.centeredText(font, subtitle, width / 2, 24, 0xFFAAAAAA);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override public void onClose() { config.save(); MinecraftGuiAccess.setScreen(minecraft, parent); }
    @Override public boolean isPauseScreen() { return false; }

    private static final class MacroButton extends AbstractButton {
        private final Runnable action;
        private MacroButton(int x, int y, int width, int height, String label, Runnable action) {
            super(x, y, width, height, Component.literal(label));
            this.action = action;
        }
        @Override public void onPress(InputWithModifiers input) { action.run(); }
        @Override protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
            graphics.fill(getX(), getY(), getRight(), getBottom(), isHovered() ? 0xFF8B5CF6 : 0xFF292930);
            graphics.centeredText(Minecraft.getInstance().font, getMessage(), getX() + getWidth() / 2, getY() + 6, 0xFFFFFFFF);
        }
        @Override protected void updateWidgetNarration(NarrationElementOutput output) { defaultButtonNarrationText(output); }
    }
}
