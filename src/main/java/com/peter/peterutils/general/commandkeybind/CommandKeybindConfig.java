package com.peter.peterutils.general.commandkeybind;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileReader;
import java.io.FileWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class CommandKeybindConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("peterutils-command-keybind");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("peterutils-command-keybind.json");
    private static CommandKeybindConfig instance;

    public boolean enabled = false;
    /** Legacy single-macro fields, retained so existing configs migrate cleanly. */
    public String command = "";
    public int keyCode = -1;
    public List<Macro> macros = new ArrayList<>();

    public static final class Macro {
        public String command = "";
        public int keyCode = -1;

        public Macro() { }
        public Macro(String command, int keyCode) { this.command = command; this.keyCode = keyCode; }
    }

    public static CommandKeybindConfig get() {
        if (instance == null) instance = load();
        return instance;
    }

    private static CommandKeybindConfig load() {
        if (FILE.toFile().exists()) {
            try (Reader reader = new FileReader(FILE.toFile())) {
                CommandKeybindConfig value = GSON.fromJson(reader, CommandKeybindConfig.class);
                if (value != null) {
                    if (value.command == null) value.command = "";
                    if (value.macros == null) value.macros = new ArrayList<>();
                    value.macros.removeIf(macro -> macro == null);
                    for (Macro macro : value.macros) if (macro.command == null) macro.command = "";
                    if (value.macros.isEmpty() && (!value.command.isBlank() || MacroBinding.isBound(value.keyCode))) {
                        value.macros.add(new Macro(value.command, value.keyCode));
                        value.command = "";
                        value.keyCode = -1;
                        value.save();
                    }
                    return value;
                }
            } catch (Exception e) {
                LOGGER.error("Failed to load command-keybind config", e);
            }
        }
        CommandKeybindConfig value = new CommandKeybindConfig();
        value.save();
        return value;
    }

    public void save() {
        try (Writer writer = new FileWriter(FILE.toFile())) {
            GSON.toJson(this, writer);
        } catch (Exception e) {
            LOGGER.error("Failed to save command-keybind config", e);
        }
    }
}
