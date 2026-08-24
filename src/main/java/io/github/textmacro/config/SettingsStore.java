package io.github.textmacro.config;

import io.github.textmacro.model.AppSettings;
import io.github.textmacro.model.MacroEntry;
import io.github.textmacro.model.SendMode;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public final class SettingsStore {
    private static final String DIRECTORY_NAME = ".text-macro";
    private static final String FILE_NAME = "config.properties";

    private final Path configFile;

    public SettingsStore() {
        this(Path.of(System.getProperty("user.home"), DIRECTORY_NAME, FILE_NAME));
    }

    public SettingsStore(Path configFile) {
        this.configFile = configFile;
    }

    public Path configFile() {
        return configFile;
    }

    public AppSettings load() throws IOException {
        AppSettings settings = new AppSettings();
        if (!Files.isRegularFile(configFile)) {
            return settings;
        }
        if (Files.size(configFile) > AppSettings.MAX_CONFIG_FILE_BYTES) {
            throw new IOException("Configuration file exceeds the 8 MB limit.");
        }

        Properties properties = new Properties();
        try (BufferedReader reader = Files.newBufferedReader(configFile, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }

        settings.setMode(parseMode(properties.getProperty("mode")));
        settings.setFixedText(properties.getProperty("fixedText", ""));
        settings.setIntervalMillis(parseLong(
                properties.getProperty("intervalMillis"),
                AppSettings.DEFAULT_INTERVAL_MILLIS
        ));
        settings.setMinimizeOnStart(parseBoolean(properties, "minimizeOnStart", true));
        settings.setRestoreClipboard(parseBoolean(properties, "restoreClipboard", true));
        settings.setShowStartWarning(parseBoolean(properties, "showStartWarning", true));
        settings.setUiLanguage(properties.getProperty("uiLanguage", "zh-CN"));

        int entryCount = Math.max(
                0,
                Math.min(
                        AppSettings.MAX_RANDOM_ENTRIES,
                        parseInt(properties.getProperty("entryCount"), 0)
                )
        );
        List<MacroEntry> entries = new ArrayList<>(entryCount);
        for (int index = 0; index < entryCount; index++) {
            String text = properties.getProperty("entry." + index + ".text", "");
            boolean enabled = Boolean.parseBoolean(
                    properties.getProperty("entry." + index + ".enabled", "true")
            );
            entries.add(new MacroEntry(enabled, text));
        }
        settings.setEntries(entries);
        return settings;
    }

    public void save(AppSettings settings) throws IOException {
        Properties properties = new Properties();
        properties.setProperty("version", "1");
        properties.setProperty("mode", settings.mode().name());
        properties.setProperty("fixedText", settings.fixedText());
        properties.setProperty("intervalMillis", Long.toString(settings.intervalMillis()));
        properties.setProperty("minimizeOnStart", Boolean.toString(settings.minimizeOnStart()));
        properties.setProperty("restoreClipboard", Boolean.toString(settings.restoreClipboard()));
        properties.setProperty("showStartWarning", Boolean.toString(settings.showStartWarning()));
        properties.setProperty("uiLanguage", settings.uiLanguage());

        List<MacroEntry> entries = settings.entries();
        properties.setProperty("entryCount", Integer.toString(entries.size()));
        for (int index = 0; index < entries.size(); index++) {
            MacroEntry entry = entries.get(index);
            properties.setProperty("entry." + index + ".enabled", Boolean.toString(entry.enabled()));
            properties.setProperty("entry." + index + ".text", entry.text());
        }

        Path parent = configFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path tempFile = configFile.resolveSibling(configFile.getFileName() + ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(tempFile, StandardCharsets.UTF_8)) {
            properties.store(writer, "Text Macro settings");
        }
        try {
            Files.move(
                    tempFile,
                    configFile,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
            );
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(tempFile, configFile, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private SendMode parseMode(String value) {
        try {
            return SendMode.valueOf(value);
        } catch (IllegalArgumentException | NullPointerException exception) {
            return SendMode.FIXED;
        }
    }

    private boolean parseBoolean(Properties properties, String key, boolean defaultValue) {
        String value = properties.getProperty(key);
        return value == null ? defaultValue : Boolean.parseBoolean(value);
    }

    private long parseLong(String value, long defaultValue) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException exception) {
            return defaultValue;
        }
    }

    private int parseInt(String value, int defaultValue) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return defaultValue;
        }
    }
}
