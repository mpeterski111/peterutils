package com.peter.peterutils.general.chatalerts;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.peter.peterutils.PeterUtilsClient;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

public final class ChatAlertsConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ChatAlertsConfig instance;
    public boolean enabled;
    public List<Alert> alerts;
    public int selectedAlert;

    // Read the old single-alert format once; null fields are omitted on save.
    private String trigger;
    private String title;
    private Double seconds;
    private Double scale;
    private Integer textRgb;

    public static final class Alert {
        public String name = "";
        public boolean enabled = true;
        public String trigger = "";
        public String title = "";
        public double seconds = 2;
        public double scale = 2;
        public int textRgb = 0xFFFFFF;

        void normalize() {
            name = limit(name, 48);
            trigger = limit(trigger, 1024);
            title = limit(title, 160);
            seconds = Double.isFinite(seconds) ? Math.clamp(seconds, 0.5, 30) : 2;
            scale = Double.isFinite(scale) ? Math.clamp(scale, 0.5, 4) : 2;
            textRgb &= 0xFFFFFF;
        }
    }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("peterutils-chat-alerts.json"); }

    public static ChatAlertsConfig get() {
        if (instance == null) {
            if (Files.isRegularFile(file())) {
                try (var reader = Files.newBufferedReader(file())) { instance = GSON.fromJson(reader, ChatAlertsConfig.class); }
                catch (Exception error) { PeterUtilsClient.LOGGER.error("Could not load Custom Chat Alerts settings", error); }
            }
            if (instance == null) instance = new ChatAlertsConfig();
            boolean migrate = instance.alerts == null;
            instance.normalize();
            if (migrate) instance.save();
        }
        return instance;
    }

    void normalize() {
        if (alerts == null) {
            alerts = new ArrayList<>();
            Alert first = new Alert();
            first.name = "Alert 1";
            first.trigger = trigger;
            first.title = title;
            if (seconds != null) first.seconds = seconds;
            if (scale != null) first.scale = scale;
            if (textRgb != null) first.textRgb = textRgb;
            alerts.add(first);
        }
        alerts.removeIf(alert -> alert == null);
        alerts.forEach(Alert::normalize);
        selectedAlert = alerts.isEmpty() ? 0 : Math.clamp(selectedAlert, 0, alerts.size() - 1);
        trigger = title = null;
        seconds = scale = null;
        textRgb = null;
    }

    public Alert selected() {
        if (alerts == null) normalize();
        if (alerts.isEmpty()) return null;
        selectedAlert = Math.clamp(selectedAlert, 0, alerts.size() - 1);
        return alerts.get(selectedAlert);
    }

    void addAlert() {
        if (alerts == null) normalize();
        Alert alert = new Alert();
        alert.name = "Alert " + (alerts.size() + 1);
        alerts.add(alert);
        selectedAlert = alerts.size() - 1;
    }

    void deleteSelected() {
        if (selected() != null) alerts.remove(selectedAlert);
        selectedAlert = alerts.isEmpty() ? 0 : Math.min(selectedAlert, alerts.size() - 1);
    }

    List<String> labels() {
        if (alerts == null) normalize();
        if (alerts.isEmpty()) return List.of("No alerts");
        return IntStream.range(0, alerts.size()).mapToObj(index -> (index + 1) + ". "
            + (alerts.get(index).name.isBlank() ? "Alert" : alerts.get(index).name)).toList();
    }

    String selectedLabel() { return labels().get(selected() == null ? 0 : selectedAlert); }

    void selectLabel(String label) {
        int index = labels().indexOf(label);
        if (index >= 0 && !alerts.isEmpty()) selectedAlert = index;
    }

    Alert match(String message, UnaryOperator<String> visibleText) {
        if (!enabled || alerts == null) return null;
        String visible = visibleText.apply(message);
        for (Alert alert : alerts) {
            if (alert.enabled && ChatAlertState.matches(visibleText.apply(alert.trigger), visible)) return alert;
        }
        return null;
    }

    private static String limit(String text, int length) {
        return text == null ? "" : text.substring(0, Math.min(length, text.length()));
    }

    public void save() {
        normalize();
        Path temporary = null;
        try {
            Files.createDirectories(file().getParent());
            temporary = Files.createTempFile(file().getParent(), "peterutils-chat-alerts-", ".tmp");
            try (var writer = Files.newBufferedWriter(temporary)) { GSON.toJson(this, writer); }
            try { Files.move(temporary, file(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException unsupported) { Files.move(temporary, file(), StandardCopyOption.REPLACE_EXISTING); }
        } catch (Exception error) { PeterUtilsClient.LOGGER.error("Could not save Custom Chat Alerts settings", error); }
        finally {
            if (temporary != null) {
                try { Files.deleteIfExists(temporary); }
                catch (Exception error) { PeterUtilsClient.LOGGER.warn("Could not remove temporary chat alert settings", error); }
            }
        }
    }
}
