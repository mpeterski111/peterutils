package com.peter.peterutils;

import com.mojang.blaze3d.platform.InputConstants;
import com.peter.peterutils.general.commandkeybind.CommandKeybindConfig;
import com.peter.peterutils.general.commandkeybind.MacroBinding;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class ChatMacrosScreen extends CopyableScreen {
    private final CommandKeybindConfig config = CommandKeybindConfig.get();
    private MacroButton keybindButton;
    private boolean rebinding;

    public ChatMacrosScreen() {
        super(Component.literal("Chat Macros"));
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(300, width - 30);
        int left = (width - panelWidth) / 2;
        int top = Math.max(35, height / 2 - 65);

        EditBox command = new EditBox(font, left, top + 25, panelWidth, 20, Component.literal("Command"));
        command.setMaxLength(256);
        command.setValue(config.command == null ? "" : config.command);
        command.setHint(Component.literal("/command arguments"));
        command.setResponder(value -> { config.command = value; config.save(); });
        addRenderableWidget(command);

        keybindButton = new MacroButton(left, top + 58, panelWidth, 20, keyLabel(), () -> rebinding = true);
        addRenderableWidget(keybindButton);
        addRenderableWidget(new MacroButton(left, top + 91, (panelWidth - 6) / 2, 20,
            enabledLabel(), () -> {
                config.enabled = !config.enabled;
                config.save();
                rebuildWidgets();
            }));
        addRenderableWidget(new MacroButton(left + (panelWidth + 6) / 2, top + 91,
            (panelWidth - 6) / 2, 20, "Done", this::onClose));
        setInitialFocus(command);
    }

    private String enabledLabel() {
        return config.enabled ? "Enabled" : "Disabled";
    }

    private String keyLabel() {
        if (rebinding) return "Press key / mouse (Esc clears)";
        return "Keybind: " + MacroBinding.label(config.keyCode,
            code -> InputConstants.getKey(new KeyEvent(code, 0, 0)).getDisplayName().getString());
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (rebinding) {
            config.keyCode = MacroBinding.mouse(MinecraftVersionCompat.portableMouseButton(event.button()));
            config.save();
            rebinding = false;
            keybindButton.setMessage(Component.literal(keyLabel()));
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (rebinding) {
            config.keyCode = event.key() == InputConstants.KEY_ESCAPE ? -1 : event.key();
            config.save();
            rebinding = false;
            keybindButton.setMessage(Component.literal(keyLabel()));
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0xB0101014);
        graphics.centeredText(font, title, width / 2, Math.max(15, height / 2 - 65), 0xFFFFFFFF);
        int panelWidth = Math.min(300, width - 30);
        graphics.text(font, "Command", (width - panelWidth) / 2, Math.max(35, height / 2 - 65) + 12,
            0xFFBBBBBB, false);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        config.save();
        MinecraftGuiAccess.setScreen(minecraft, null);
    }

    @Override public boolean isPauseScreen() { return false; }

    private static final class MacroButton extends AbstractButton {
        private final Runnable action;

        private MacroButton(int x, int y, int width, int height, String label, Runnable action) {
            super(x, y, width, height, Component.literal(label));
            this.action = action;
        }

        @Override public void onPress(InputWithModifiers input) { action.run(); }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
            graphics.fill(getX(), getY(), getRight(), getBottom(), isHovered() ? 0xFF8B5CF6 : 0xFF292930);
            graphics.centeredText(MinecraftHolder.font(), getMessage(), getX() + getWidth() / 2, getY() + 6, 0xFFFFFFFF);
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput output) { defaultButtonNarrationText(output); }
    }

    private static final class MinecraftHolder {
        private static net.minecraft.client.gui.Font font() {
            return net.minecraft.client.Minecraft.getInstance().font;
        }
    }
}
