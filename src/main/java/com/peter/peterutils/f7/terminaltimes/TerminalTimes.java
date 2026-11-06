package com.peter.peterutils.f7.terminaltimes;

import com.peter.peterutils.MinecraftGuiAccess;
import com.peter.peterutils.ChatMessages;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Goldor terminal splits based on the same server chat events used by Odin. */
public final class TerminalTimes {
    private static final Pattern COMPLETION = Pattern.compile(
        "^(?:\\[[^]]+]\\s*)?(.{1,16}?) (activated|completed) a (terminal|lever|device)! \\((\\d+)/(\\d+)\\).*$",
        Pattern.CASE_INSENSITIVE);
    private static final String START = "Who dares trespass into my domain?";
    private static final String GATE = "The gate has been destroyed!";
    private static final String CORE = "The Core entrance is opening!";

    private static final List<Double> sectionTimes = new ArrayList<>();
    private static final Map<String, Long> playerLastCompletion = new HashMap<>();
    private static boolean active;
    private static boolean gateDestroyed;
    private static boolean summarySent;
    private static int completed;
    private static int total = 7;
    private static long phaseStart;
    private static long sectionStart;
    private static Screen observedScreen;
    private static String openedTerminal;
    private static long terminalOpenedAt;
    private static ClientLevel simonSaysLevel;
    private static ClientLevel simonSaysTitleLevel;
    private static String simonSaysTitle;
    private static long simonSaysTitleUntil;

    private TerminalTimes() { }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (MinecraftGuiAccess.screen(client) == observedScreen) return;
            if (isOdinSimulator(observedScreen) && isOdinSimulatorMenu(MinecraftGuiAccess.screen(client))) {
                recordSimulatorTime(System.nanoTime(), TerminalTimesConfig.get());
            }
            observedScreen = MinecraftGuiAccess.screen(client);
            if (MinecraftGuiAccess.screen(client) != null && TerminalTimesConfig.get().enabled) {
                String title = MinecraftGuiAccess.screen(client).getTitle().getString();
                if (isTerminalTitle(title)) {
                    openedTerminal = title;
                    terminalOpenedAt = System.nanoTime();
                }
            }
        });
        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
            TerminalTimesConfig config = TerminalTimesConfig.get();
            if (overlay || !config.enabled) return message;
            String line = message.getString().trim().replaceAll("§[0-9a-fk-or]", "");
            long now = System.nanoTime();

            if (line.contains(START)) {
                simonSaysLevel = null;
                start(now);
                return message;
            }
            if (active && line.toLowerCase(Locale.ROOT).contains(CORE.toLowerCase(Locale.ROOT))) {
                simonSaysLevel = null;
                finishSection(now);
                active = false;
                showSummary(now);
                return message;
            }
            if (active && line.contains(GATE)) {
                if (completed == total && sectionTimes.size() < 3) finishSection(now);
                else gateDestroyed = true;
                return message;
            }

            Matcher match = COMPLETION.matcher(line);
            if (!match.matches()) return message;
            if (!active) start(now);
            boolean terminal = match.group(3).equalsIgnoreCase("terminal");
            Double localTerminalSeconds = terminal ? currentLocalTerminalSeconds(match.group(1), now) : null;
            int current = Integer.parseInt(match.group(4));
            int newTotal = Integer.parseInt(match.group(5));
            String progress = current + "/" + newTotal;
            String totalTime = String.format(Locale.ROOT, " (%s%.2fs)",
                config.showTotalLabel ? "Total: " : "", elapsed(phaseStart, now));
            Component personalTime = localTerminalSeconds != null
                ? recordPersonalTime(progress, localTerminalSeconds, totalTime, config) : null;
            if (current < completed) finishSection(now);
            Minecraft client = Minecraft.getInstance();
            boolean localPlayer = match.group(1).equalsIgnoreCase("You")
                || (client.player != null && match.group(1).equalsIgnoreCase(client.player.getName().getString()));
            String playerKey = localPlayer ? "local" : match.group(1).toLowerCase(Locale.ROOT);
            long previousCompletion = playerLastCompletion.getOrDefault(playerKey, sectionStart);
            playerLastCompletion.put(playerKey, now);
            completed = current;
            total = newTotal;
            if (current == newTotal && gateDestroyed && sectionTimes.size() < 3) finishSection(now);
            if (localPlayer && terminal) return personalTime != null ? personalTime : message;
            boolean simonSays = localPlayer && match.group(3).equalsIgnoreCase("device")
                && simonSaysLevel != null && simonSaysLevel == client.level;
            if (simonSays) simonSaysLevel = null;
            if (!config.terminalSplits || (!localPlayer && !config.otherPlayers)) return message;
            String time = String.format(Locale.ROOT, "%.2f", elapsed(previousCompletion, now));
            if (simonSays) {
                simonSaysTitle = time;
                simonSaysTitleLevel = client.level;
                simonSaysTitleUntil = now + 2_000_000_000L;
            }
            return formatCompletion(progress, time, totalTime, config.splitColorRgb);
        });
    }

    public static void markSimonSaysStarted(ClientLevel level) {
        if (TerminalTimesConfig.get().enabled) simonSaysLevel = level;
    }

    public static void renderSimonSaysTitle(GuiGraphicsExtractor graphics, Minecraft client) {
        TerminalTimesConfig config = TerminalTimesConfig.get();
        if (!config.enabled || !config.terminalSplits || simonSaysTitle == null
            || System.nanoTime() - simonSaysTitleUntil >= 0 || simonSaysTitleLevel != client.level
            || client.player == null || MinecraftGuiAccess.hudHidden(client)) return;
        graphics.pose().pushMatrix();
        graphics.pose().translate(graphics.guiWidth() / 2.0f, graphics.guiHeight() / 2.0f);
        graphics.pose().scale(1.5f, 1.5f);
        graphics.text(client.font, simonSaysTitle, -client.font.width(simonSaysTitle) / 2,
            -client.font.lineHeight / 2, 0xFFFFFFFF, true);
        graphics.pose().popMatrix();
    }

    private static boolean isTerminalTitle(String title) {
        return title.equals("Correct all the panes!") || title.equals("Change all to same color!")
            || title.equals("Click in order!") || title.startsWith("What starts with:")
            || title.startsWith("Select all the ") || title.equals("Click the button on time!");
    }

    private static boolean isOdinSimulator(Screen screen) {
        if (screen == null) return false;
        for (Class<?> type = screen.getClass(); type != null; type = type.getSuperclass()) {
            if (type.getName().equals("com.odtheking.odin.features.impl.boss.termsim.TermSimGUI")) return true;
        }
        return false;
    }

    private static boolean isOdinSimulatorMenu(Screen screen) {
        return screen != null && screen.getClass().getName()
            .equals("com.odtheking.odin.features.impl.boss.termsim.StartGUI");
    }

    private static void recordSimulatorTime(long now, TerminalTimesConfig config) {
        if (!config.enabled || !config.terminalTimes || openedTerminal == null || terminalOpenedAt == 0) return;
        double seconds = elapsed(terminalOpenedAt, now);
        String title = openedTerminal;
        openedTerminal = null;
        terminalOpenedAt = 0;
        if (seconds <= 0 || seconds > 120) return;
        String key = "termsim:" + title;
        double oldBest = config.personalBests.getOrDefault(key, 9999.0);
        boolean newBest = seconds < oldBest;
        if (newBest) {
            config.personalBests.put(key, seconds);
            config.save();
        }
        send(String.format(Locale.ROOT, "PA> %s (termsim) solved in %.3fs! %s",
            title, seconds, newBest
                ? String.format(Locale.ROOT, "(New PB) Old PB was %.3f", oldBest)
                : String.format(Locale.ROOT, "(PB: %.3fs)", oldBest)));
    }

    private static Component recordPersonalTime(String progress, double seconds, String totalTime, TerminalTimesConfig config) {
        String title = openedTerminal;
        openedTerminal = null;
        terminalOpenedAt = 0;
        if (!config.terminalTimes) return null;
        Double best = config.personalBests.get(title);
        boolean newBest = best == null || seconds < best;
        if (newBest) {
            config.personalBests.put(title, seconds);
            config.save();
        }
        return formatCompletion(progress, String.format(Locale.ROOT, "%.2f", seconds), totalTime, config.splitColorRgb);
    }

    private static Component formatCompletion(String progress, String time, String totalTime, int splitColorRgb) {
        return ChatMessages.grey(progress + " (")
            .append(Component.literal(time + "s").withStyle(style -> style.withColor(TextColor.fromRgb(splitColorRgb))))
            .append(ChatMessages.grey(")" + totalTime));
    }

    private static Double currentLocalTerminalSeconds(String player, long now) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || openedTerminal == null || terminalOpenedAt == 0
            || now - terminalOpenedAt > 120_000_000_000L
            || !(player.equalsIgnoreCase("You") || player.equalsIgnoreCase(client.player.getName().getString()))) {
            return null;
        }
        return elapsed(terminalOpenedAt, now);
    }

    public static void resetPbs() {
        TerminalTimesConfig config = TerminalTimesConfig.get();
        config.personalBests.clear();
        config.save();
        send("PA> PBs have been reset");
    }

    public static void setEnabled(boolean enabled) {
        TerminalTimesConfig.get().enabled = enabled;
        TerminalTimesConfig.get().save();
        if (!enabled) {
            active = false;
            simonSaysLevel = null;
            simonSaysTitle = null;
            simonSaysTitleLevel = null;
        }
    }

    private static void start(long now) {
        active = true;
        sectionTimes.clear();
        playerLastCompletion.clear();
        phaseStart = now;
        sectionStart = now;
        completed = 0;
        total = 7;
        gateDestroyed = false;
        summarySent = false;
    }

    private static void finishSection(long now) {
        if (sectionTimes.size() >= 4) return;
        sectionTimes.add(elapsed(sectionStart, now));
        playerLastCompletion.clear();
        sectionStart = now;
        completed = 0;
        total = 7;
        gateDestroyed = false;
    }

    private static void showSummary(long now) {
        if (summarySent || !TerminalTimesConfig.get().terminalSplits || sectionTimes.isEmpty()) return;
        summarySent = true;
        send(String.format(Locale.ROOT, "PA> Terminals took (%.2fs)", elapsed(phaseStart, now)));
        StringBuilder summary = new StringBuilder("PA> Times: ");
        for (int i = 0; i < sectionTimes.size(); i++) {
            if (i > 0) summary.append(" | ");
            summary.append(String.format(Locale.ROOT, "S%d %.2fs", i + 1, sectionTimes.get(i)));
        }
        summary.append(String.format(Locale.ROOT, " | Total: %.2fs", elapsed(phaseStart, now)));
        send(summary.toString());
    }

    private static void send(String text) {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            if (client.player != null) client.player.sendSystemMessage(ChatMessages.grey(text));
        });
    }

    private static double elapsed(long start, long now) {
        return (now - start) / 1_000_000_000.0;
    }
}
