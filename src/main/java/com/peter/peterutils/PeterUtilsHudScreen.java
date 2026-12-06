package com.peter.peterutils;

import com.peter.peterutils.f7.dragons.DragonTimerConfig;
import com.peter.peterutils.f7.dragons.DragonTimers;

import com.peter.peterutils.general.autoclicker.CpsCounterConfig;
import com.peter.peterutils.general.autoclicker.CpsHud;
import com.peter.peterutils.f7.storm.StormAlerts;
import com.peter.peterutils.f7.storm.StormConfig;
import com.peter.peterutils.f7.storm.StormTimer;
import com.peter.peterutils.f7.termreminder.TermReminder;
import com.peter.peterutils.f7.termreminder.TermReminderConfig;
import com.peter.peterutils.dungeons.secrettimers.SecretTimers;
import com.peter.peterutils.dungeons.secrettimers.SecretTimersConfig;
import com.peter.peterutils.dungeons.relic.RelicTimer;
import com.peter.peterutils.dungeons.relic.RelicConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Preview and position the PeterUtils HUD elements. */
public class PeterUtilsHudScreen extends CopyableScreen {
    private enum Preview {
        ALL("All"),
        STORM_TIMER("Storm Timer"),
        STORM_CRUSHED("Storm Crushed"),
        STORM_DEATH("Storm Death"),
        DRAGON_TIMERS("M7 Dragons");

        final String label;

        Preview(String label) { this.label = label; }
    }

    private final CpsCounterConfig config = CpsCounterConfig.get();
    private final DragonTimerConfig dragonConfig = DragonTimerConfig.get();
    private Preview focus = Preview.ALL;
    private String selectedElement;
    private CycleButton<Preview> previewPicker;
    private boolean dragging;
    private boolean draggingStorm;
    private boolean draggingStormAlerts;
    private boolean draggingStormDeath;
    private boolean draggingDragons;
    private boolean draggingReminder;
    private boolean resizingReminder;
    private boolean resizingStorm;
    private boolean resizingCps;
    private boolean draggingSecret, resizingSecret;
    private boolean draggingRelic, resizingRelic;
    private int lastMouseX, lastMouseY;
    private int reminderWidth() { return TermReminder.width(font, "Duplex Term"); }
    private int reminderX() { return TermReminder.x(width, reminderWidth()); }
    private int reminderY() { return TermReminder.y(height); }
    private final StormConfig storm = StormConfig.get();
    private String stormPreview() { return StormTimer.formatTime(12.34); }
    private int stormWidth() { return StormTimer.width(font, stormPreview()); }
    private int stormX() { return StormTimer.hudX(width, stormWidth()); }
    private int stormY() { return StormTimer.hudY(height); }
    private int stormAlertsWidth() { return StormAlerts.width(font, StormAlerts.preview()); }
    private int stormAlertsX() { return StormAlerts.hudX(width, stormAlertsWidth()); }
    private int stormAlertsY() { return StormAlerts.hudY(height); }
    private int stormDeathWidth() { return StormAlerts.width(font, StormAlerts.deathPreview()); }
    private int stormDeathX() { return StormAlerts.deathX(width, stormDeathWidth()); }
    private int stormDeathY() { return StormAlerts.deathY(height); }
    private String secretPreview() { return "12.34s"; }
    private int secretWidth() { return SecretTimers.width(font, secretPreview()); }
    private int secretX() { return SecretTimers.hudX(width, secretWidth()); }
    private int secretY() { return SecretTimers.hudY(height); }
    private String relicPreview() { return RelicTimer.preview(); }
    private int relicWidth() { return RelicTimer.width(font, relicPreview()); }
    private int relicX() { return RelicTimer.hudX(width, relicWidth()); }
    private int relicY() { return RelicTimer.hudY(height); }
    private int dragonWidth() { return DragonTimers.width(font, DragonTimers.preview()); }
    private int dragonX() { return DragonTimers.hudX(width, dragonWidth()); }
    private int dragonY() { return DragonTimers.hudY(height, font); }
    private int dragOffsetX;
    private int dragOffsetY;
    private final Screen parent;

    public PeterUtilsHudScreen() { this(null); }

    public PeterUtilsHudScreen(Screen parent) {
        super(Component.literal("PeterUtils HUD"));
        this.parent = parent;
    }

    @Override protected void init() {
        int buttonWidth = Math.min(160, width);
        previewPicker = addRenderableWidget(CycleButton.builder(value -> Component.literal(value.label), focus)
            .withValues(Preview.values())
            .create((width - buttonWidth) / 2, 38, buttonWidth, 20, Component.literal("Preview"),
                (button, value) -> {
                    focus = value;
                    selectedElement = null;
                }));
    }

    private boolean shows(Preview preview) {
        return focus == Preview.ALL || focus == preview;
    }

    private String preview() { return CpsHud.previewText(config, 12); }
    private int hudWidth() { return CpsHud.scaledWidth(font, preview()); }
    private int x() { return CpsHud.clampX(config.cpsHudX, width, hudWidth()); }
    private int y() { return CpsHud.clampY(config.cpsHudY, height, CpsHud.scaledHeight()); }

    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        graphics.fill(0, 0, width, height, 0x70000000);
        graphics.centeredText(font, "Hover an element + R: reset position and size", width / 2, 24, 0xFFC5C5C5);
        graphics.centeredText(font, "Left-click + drag to move. Hover + scroll to resize. Esc saves.",
            width / 2, 12, 0xFFFFFFFF);
        if (focus == Preview.ALL) {
            int x = x();
            int y = y();
            CpsHud.draw(graphics, font, config, preview(), x, y);
            graphics.outline(x - 1, y - 1, hudWidth() + 2, CpsHud.scaledHeight() + 2, 0xFFFFFFFF);
            TermReminder.draw(graphics, font, "Duplex Term", reminderX(), reminderY());
            graphics.outline(reminderX() - 1, reminderY() - 1, reminderWidth() + 2, TermReminder.height() + 2, 0xFFFFFFFF);
            SecretTimers.draw(graphics, font, secretPreview(), secretX(), secretY());
            graphics.outline(secretX() - 1, secretY() - 1, secretWidth() + 2, SecretTimers.height(font) + 2, 0xFFFFFFFF);
            RelicTimer.draw(graphics, font, relicPreview(), relicX(), relicY());
            graphics.outline(relicX() - 1, relicY() - 1, relicWidth() + 2, RelicTimer.height(font) + 2, 0xFFFFFFFF);
        }
        if (shows(Preview.STORM_TIMER)) {
            StormTimer.draw(graphics, font, stormPreview(), stormX(), stormY());
            graphics.outline(stormX() - 1, stormY() - 1, stormWidth() + 2, StormTimer.height() + 2, 0xFFFFFFFF);
        }
        if (shows(Preview.STORM_CRUSHED)) {
            StormAlerts.draw(graphics, font, StormAlerts.preview(), stormAlertsX(), stormAlertsY(), storm.crushTextRgb);
            graphics.outline(stormAlertsX() - 1, stormAlertsY() - 1, stormAlertsWidth() + 2, StormAlerts.height() + 2, 0xFFFFFFFF);
        }
        if (shows(Preview.STORM_DEATH)) {
            StormAlerts.draw(graphics, font, StormAlerts.deathPreview(), stormDeathX(), stormDeathY(), storm.alertsTextRgb);
            graphics.outline(stormDeathX() - 1, stormDeathY() - 1, stormDeathWidth() + 2, StormAlerts.height() + 2, 0xFFFFFFFF);
        }
        if (shows(Preview.DRAGON_TIMERS)) {
            DragonTimers.drawPreview(graphics, font, dragonX(), dragonY());
            graphics.outline(dragonX() - 1, dragonY() - 1, dragonWidth() + 2, DragonTimers.height(font) + 2, 0xFFFFFFFF);
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        if (selectedElement != null) {
            String hint = "Left + drag to move " + selectedElement;
            int textWidth = font.width(hint);
            float scale = Math.min(1f, Math.max(1, width - 16) / (float) Math.max(1, textWidth));
            int hintHeight = (int) Math.ceil(font.lineHeight * scale);
            int hintY = Math.max(0, height - hintHeight - 8);
            int hintWidth = (int) Math.ceil(textWidth * scale);
            int hintX = (width - hintWidth) / 2;
            graphics.pose().pushMatrix();
            graphics.pose().translate(hintX, hintY);
            graphics.pose().scale(scale, scale);
            graphics.text(font, hint, 0, 0, 0xFFFFFFFF, true);
            graphics.pose().popMatrix();
        }
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int button = MinecraftVersionCompat.portableMouseButton(event.button());
        if (previewPicker.isMouseOver(event.x(), event.y())) return super.mouseClicked(event, doubleClick);
        if (button == 0) selectedElement = null;
        if (button == 0 && shows(Preview.DRAGON_TIMERS)
            && overEvent(event, dragonX() - 1, dragonY() - 1, dragonWidth() + 2, DragonTimers.height(font) + 2)) {
            draggingDragons = true;
            selectedElement = "M7 Dragons";
            dragOffsetX = (int) event.x() - dragonX();
            dragOffsetY = (int) event.y() - dragonY();
            return true;
        }
        if (button == 0 && shows(Preview.STORM_DEATH)
            && overEvent(event, stormDeathX() - 1, stormDeathY() - 1, stormDeathWidth() + 2, StormAlerts.height() + 2)) {
            draggingStormDeath = true;
            selectedElement = "Storm Death";
            dragOffsetX = (int) event.x() - stormDeathX();
            dragOffsetY = (int) event.y() - stormDeathY();
            return true;
        }
        if (button == 0 && shows(Preview.STORM_CRUSHED)
            && overEvent(event, stormAlertsX() - 1, stormAlertsY() - 1, stormAlertsWidth() + 2, StormAlerts.height() + 2)) {
            draggingStormAlerts = true;
            selectedElement = "Storm Crushed";
            dragOffsetX = (int) event.x() - stormAlertsX();
            dragOffsetY = (int) event.y() - stormAlertsY();
            return true;
        }
        if (shows(Preview.STORM_TIMER)) {
            if (button == 0 && overEvent(event, stormX() - 1, stormY() - 1, stormWidth() + 2, StormTimer.height() + 2)) {
                draggingStorm = true;
                selectedElement = "Storm Timer";
                dragOffsetX = (int) event.x() - stormX();
                dragOffsetY = (int) event.y() - stormY();
                return true;
            }
            if (button == 2 && overEvent(event, stormX(), stormY(), stormWidth(), StormTimer.height())) {
                resizingStorm = true;
                return true;
            }
        }
        if (focus != Preview.ALL) return super.mouseClicked(event, doubleClick);
        if (button == 2 && overEvent(event, secretX(), secretY(), secretWidth(), SecretTimers.height(font))) {
            resizingSecret = true; return true;
        }
        if (button == 2 && overEvent(event, relicX(), relicY(), relicWidth(), RelicTimer.height(font))) {
            resizingRelic = true; return true;
        }
        if (button == 0 && overEvent(event, secretX() - 1, secretY() - 1, secretWidth() + 2, SecretTimers.height(font) + 2)) {
            selectedElement = "Secret Timers";
            draggingSecret = true; dragOffsetX = (int) event.x() - secretX(); dragOffsetY = (int) event.y() - secretY(); return true;
        }
        if (button == 0 && overEvent(event, relicX() - 1, relicY() - 1, relicWidth() + 2, RelicTimer.height(font) + 2)) {
            selectedElement = "Relic Timer";
            draggingRelic = true; dragOffsetX = (int) event.x() - relicX(); dragOffsetY = (int) event.y() - relicY(); return true;
        }
        if (button == 2 && event.x() >= reminderX() && event.x() < reminderX() + reminderWidth()
            && event.y() >= reminderY() && event.y() < reminderY() + TermReminder.height()) {
            resizingReminder = true;
            return true;
        }
        if (button == 2 && event.x() >= x() && event.x() < x() + hudWidth()
            && event.y() >= y() && event.y() < y() + CpsHud.scaledHeight()) {
            resizingCps = true;
            return true;
        }
        if (button == 0 && event.x() >= reminderX() - 1 && event.x() < reminderX() + reminderWidth() + 1
            && event.y() >= reminderY() - 1 && event.y() < reminderY() + TermReminder.height() + 1) {
            draggingReminder = true;
            selectedElement = "Term Reminder";
            dragOffsetX = (int) event.x() - reminderX();
            dragOffsetY = (int) event.y() - reminderY();
            return true;
        }
        int x = x();
        int y = y();
        if (MinecraftVersionCompat.portableMouseButton(event.button()) == 0 && event.x() >= x - 1 && event.x() < x + hudWidth() + 1
            && event.y() >= y - 1 && event.y() < y + CpsHud.scaledHeight() + 1) {
            dragging = true;
            selectedElement = "CPS Counter";
            dragOffsetX = (int) event.x() - x;
            dragOffsetY = (int) event.y() - y;
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (draggingDragons) {
            dragonConfig.hudX = CpsHud.clampX((int) event.x() - dragOffsetX, width, dragonWidth()) + dragonWidth() / 2;
            dragonConfig.hudY = CpsHud.clampY((int) event.y() - dragOffsetY, height, DragonTimers.height(font));
            return true;
        }
        if (draggingStormDeath) {
            storm.deathHudX = CpsHud.clampX((int) event.x() - dragOffsetX, width, stormDeathWidth());
            storm.deathHudY = CpsHud.clampY((int) event.y() - dragOffsetY, height, StormAlerts.height());
            return true;
        }
        if (draggingStormAlerts) {
            storm.alertsCentered = false;
            storm.alertsHudX = CpsHud.clampX((int) event.x() - dragOffsetX, width, stormAlertsWidth());
            storm.alertsHudY = CpsHud.clampY((int) event.y() - dragOffsetY, height, StormAlerts.height());
            return true;
        }
        if (draggingSecret) {
            var cfg = SecretTimersConfig.get();
            cfg.hudX = CpsHud.clampX((int) event.x() - dragOffsetX, width, secretWidth());
            cfg.hudY = CpsHud.clampY((int) event.y() - dragOffsetY, height, SecretTimers.height(font));
            return true;
        }
        if (draggingRelic) {
            var cfg = RelicConfig.get();
            cfg.timerX = CpsHud.clampX((int) event.x() - dragOffsetX, width, relicWidth());
            cfg.timerY = CpsHud.clampY((int) event.y() - dragOffsetY, height, RelicTimer.height(font));
            return true;
        }
        if (draggingReminder) {
            TermReminderConfig.get().centered = false;
            TermReminderConfig.get().hudX = CpsHud.clampX((int) event.x() - dragOffsetX, width, reminderWidth());
            TermReminderConfig.get().hudY = Math.max(0, Math.min((int) event.y() - dragOffsetY, height - TermReminder.height()));
            return true;
        }
        if (draggingStorm) {
            storm.centerScreen = false;
            storm.hudX = CpsHud.clampX((int) event.x() - dragOffsetX, width, stormWidth());
            storm.hudY = CpsHud.clampY((int) event.y() - dragOffsetY, height, StormTimer.height());
            return true;
        }
        if (dragging) {
            config.cpsHudX = CpsHud.clampX((int) event.x() - dragOffsetX, width, hudWidth());
            config.cpsHudY = CpsHud.clampY((int) event.y() - dragOffsetY, height, CpsHud.scaledHeight());
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (draggingDragons && MinecraftVersionCompat.portableMouseButton(event.button()) == 0) {
            draggingDragons = false;
            dragonConfig.save();
            return true;
        }
        if ((draggingStormAlerts || draggingStormDeath) && MinecraftVersionCompat.portableMouseButton(event.button()) == 0) {
            draggingStormAlerts = false;
            draggingStormDeath = false;
            storm.save();
            return true;
        }
        if (MinecraftVersionCompat.portableMouseButton(event.button()) == 2 && (resizingSecret || resizingRelic)) {
            resizingSecret = resizingRelic = false; SecretTimersConfig.get().save(); RelicConfig.get().save(); return true;
        }
        if (MinecraftVersionCompat.portableMouseButton(event.button()) == 0 && (draggingSecret || draggingRelic)) {
            draggingSecret = draggingRelic = false; SecretTimersConfig.get().save(); RelicConfig.get().save(); return true;
        }
        if (MinecraftVersionCompat.portableMouseButton(event.button()) == 2 && (resizingStorm || resizingCps)) {
            resizingStorm = resizingCps = false;
            storm.save();
            config.save();
            return true;
        }
        if (MinecraftVersionCompat.portableMouseButton(event.button()) == 2 && resizingReminder) {
            resizingReminder = false;
            TermReminderConfig.get().save();
            return true;
        }
        if (draggingReminder && MinecraftVersionCompat.portableMouseButton(event.button()) == 0) {
            draggingReminder = false;
            TermReminderConfig.get().save();
            return true;
        }
        if (draggingStorm && MinecraftVersionCompat.portableMouseButton(event.button()) == 0) {
            draggingStorm = false;
            storm.save();
            return true;
        }
        if (dragging && MinecraftVersionCompat.portableMouseButton(event.button()) == 0) {
            dragging = false;
            config.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override public void onClose() {
        TermReminderConfig.get().save();
        storm.save();
        config.save();
        SecretTimersConfig.get().save();
        RelicConfig.get().save();
        dragonConfig.save();
        MinecraftGuiAccess.setScreen(minecraft, parent);
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY == 0 || previewPicker.isMouseOver(mouseX, mouseY)) return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        float step = (float) Math.signum(scrollY) * 0.1f;
        if (shows(Preview.DRAGON_TIMERS)
            && contains(mouseX, mouseY, dragonX(), dragonY(), dragonWidth(), DragonTimers.height(font))) {
            dragonConfig.hudScale = Math.clamp(DragonTimers.scale() + step, 0.5f, 3f);
            dragonConfig.save();
            return true;
        }
        if ((shows(Preview.STORM_DEATH) && contains(mouseX, mouseY, stormDeathX(), stormDeathY(), stormDeathWidth(), StormAlerts.height()))
            || (shows(Preview.STORM_CRUSHED) && contains(mouseX, mouseY, stormAlertsX(), stormAlertsY(), stormAlertsWidth(), StormAlerts.height()))) {
            storm.alertsHudScale = Math.clamp(StormAlerts.scale() + step, 0.5f, 3f);
            storm.save();
            return true;
        }
        if (shows(Preview.STORM_TIMER) && contains(mouseX, mouseY, stormX(), stormY(), stormWidth(), StormTimer.height())) {
            storm.hudScale = Math.clamp(StormTimer.scale() + step, 0.5f, 3f);
            storm.save();
            return true;
        }
        if (focus != Preview.ALL) return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        if (contains(mouseX, mouseY, secretX(), secretY(), secretWidth(), SecretTimers.height(font))) {
            SecretTimersConfig.get().hudScale = Math.max(0.5f, Math.min(3f, SecretTimers.scale() + step));
            SecretTimersConfig.get().save(); return true;
        }
        if (contains(mouseX, mouseY, relicX(), relicY(), relicWidth(), RelicTimer.height(font))) {
            RelicConfig.get().timerScale = Math.max(0.5f, Math.min(3f, RelicTimer.scale() + step));
            RelicConfig.get().save(); return true;
        }
        if (contains(mouseX, mouseY, reminderX(), reminderY(), reminderWidth(), TermReminder.height())) {
            TermReminderConfig.get().scale = Math.max(0.5f, Math.min(3f, TermReminder.scale() + step));
            TermReminderConfig.get().save(); return true;
        }
        if (contains(mouseX, mouseY, x(), y(), hudWidth(), CpsHud.scaledHeight())) {
            config.hudScale = Math.max(0.5f, Math.min(3f, CpsHud.scale() + step));
            config.save(); return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        if (event.key() != com.mojang.blaze3d.platform.InputConstants.getKey("key.keyboard.r").getValue()) return super.keyPressed(event);
        if (shows(Preview.DRAGON_TIMERS) && over(dragonX(), dragonY(), dragonWidth(), DragonTimers.height(font))) {
            dragonConfig.hudX = dragonConfig.hudY = -1;
            dragonConfig.hudScale = 3f;
            dragonConfig.save();
        } else if (shows(Preview.STORM_DEATH) && over(stormDeathX(), stormDeathY(), stormDeathWidth(), StormAlerts.height())) {
            storm.deathHudX = storm.deathHudY = -1;
            storm.alertsHudScale = 1f;
            storm.save();
        } else if (shows(Preview.STORM_CRUSHED) && over(stormAlertsX(), stormAlertsY(), stormAlertsWidth(), StormAlerts.height())) {
            storm.alertsHudX = StormConfig.DEFAULT_ALERTS_X;
            storm.alertsHudY = StormConfig.DEFAULT_ALERTS_Y;
            storm.alertsCentered = false;
            storm.alertsHudScale = 1f;
            storm.save();
        } else if (shows(Preview.STORM_TIMER) && over(stormX(), stormY(), stormWidth(), StormTimer.height())) {
            storm.hudX = 3;
            storm.hudY = 22;
            storm.centerScreen = false;
            storm.hudScale = 1f;
            storm.save();
        } else if (focus != Preview.ALL) {
            return super.keyPressed(event);
        } else if (over(reminderX(), reminderY(), reminderWidth(), TermReminder.height())) {
            var reminder = TermReminderConfig.get();
            reminder.hudX = reminder.hudY = -1;
            reminder.centered = true;
            reminder.scale = 1f;
            reminder.save();
        } else if (over(secretX(), secretY(), secretWidth(), SecretTimers.height(font))) {
            var cfg = SecretTimersConfig.get(); cfg.hudX = cfg.hudY = -1; cfg.hudScale = 2f; cfg.save();
        } else if (over(relicX(), relicY(), relicWidth(), RelicTimer.height(font))) {
            var cfg = RelicConfig.get(); cfg.timerX = -1; cfg.timerY = 45; cfg.timerScale = 1f; cfg.save();
        } else if (over(x(), y(), hudWidth(), CpsHud.scaledHeight())) {
            config.cpsHudX = config.cpsHudY = 3;
            config.hudScale = 1f;
            config.save();
        } else return super.keyPressed(event);
        dragging = draggingStorm = draggingReminder = draggingSecret = draggingRelic = false;
        draggingStormAlerts = draggingStormDeath = false;
        draggingDragons = false;
        resizingCps = resizingStorm = resizingReminder = resizingSecret = resizingRelic = false;
        return true;
    }

    private boolean over(int x, int y, int w, int h) {
        return lastMouseX >= x && lastMouseX < x + w && lastMouseY >= y && lastMouseY < y + h;
    }

    private boolean overEvent(MouseButtonEvent event, int x, int y, int w, int h) {
        return event.x() >= x && event.x() < x + w && event.y() >= y && event.y() < y + h;
    }

    private boolean contains(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }
}



