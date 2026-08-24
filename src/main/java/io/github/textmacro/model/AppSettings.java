package io.github.textmacro.model;

import io.github.textmacro.automation.script.Script;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class AppSettings {
    public static final long DEFAULT_INTERVAL_MILLIS = 1_000L;
    public static final long MIN_INTERVAL_MILLIS = 1L;
    public static final long MAX_INTERVAL_MILLIS = 3_600_000L;
    public static final int MAX_FIXED_TEXT_CHARS = 1_000_000;
    public static final int MAX_RANDOM_ENTRIES = 10_000;
    public static final int MAX_RANDOM_ENTRY_CHARS = 20_000;
    public static final int MAX_RANDOM_TOTAL_CHARS = 2_000_000;
    public static final long MAX_CONFIG_FILE_BYTES = 8L * 1024L * 1024L;
    public static final long MAX_IMPORT_FILE_BYTES = 8L * 1024L * 1024L;

    private SendMode mode = SendMode.FIXED;
    private String fixedText = "";
    private List<MacroEntry> entries = new ArrayList<>();
    private long intervalMillis = DEFAULT_INTERVAL_MILLIS;
    private boolean minimizeOnStart = true;
    private boolean restoreClipboard = true;
    private boolean showStartWarning = true;
    private String uiLanguage = "zh-CN";
    private AntiSpamSettings antiSpamSettings = new AntiSpamSettings();
    private SendingMode sendingMode = SendingMode.CLIPBOARD;
    private boolean disclaimerAccepted = false;
    private Script startScript = null;
    private Script beforeEachScript = null;
    private Script endScript = null;

    public SendMode mode() {
        return mode;
    }

    public void setMode(SendMode mode) {
        this.mode = Objects.requireNonNullElse(mode, SendMode.FIXED);
    }

    public String fixedText() {
        return fixedText;
    }

    public void setFixedText(String fixedText) {
        String value = Objects.requireNonNullElse(fixedText, "");
        this.fixedText = value.length() <= MAX_FIXED_TEXT_CHARS
                ? value
                : value.substring(0, MAX_FIXED_TEXT_CHARS);
    }

    public List<MacroEntry> entries() {
        return List.copyOf(entries);
    }

    public void setEntries(List<MacroEntry> entries) {
        List<MacroEntry> source = entries == null ? List.of() : entries;
        ArrayList<MacroEntry> bounded = new ArrayList<>(Math.min(source.size(), MAX_RANDOM_ENTRIES));
        int totalCharacters = 0;
        for (MacroEntry entry : source) {
            if (bounded.size() >= MAX_RANDOM_ENTRIES || totalCharacters >= MAX_RANDOM_TOTAL_CHARS) {
                break;
            }
            if (entry == null) {
                continue;
            }
            String text = entry.text();
            int allowedCharacters = Math.min(
                    MAX_RANDOM_ENTRY_CHARS,
                    MAX_RANDOM_TOTAL_CHARS - totalCharacters
            );
            if (text.length() > allowedCharacters) {
                text = text.substring(0, allowedCharacters);
            }
            bounded.add(new MacroEntry(entry.enabled(), text));
            totalCharacters += text.length();
        }
        this.entries = bounded;
    }

    public long intervalMillis() {
        return intervalMillis;
    }

    public void setIntervalMillis(long intervalMillis) {
        this.intervalMillis = Math.max(MIN_INTERVAL_MILLIS, Math.min(MAX_INTERVAL_MILLIS, intervalMillis));
    }

    public boolean minimizeOnStart() {
        return minimizeOnStart;
    }

    public void setMinimizeOnStart(boolean minimizeOnStart) {
        this.minimizeOnStart = minimizeOnStart;
    }

    public boolean restoreClipboard() {
        return restoreClipboard;
    }

    public void setRestoreClipboard(boolean restoreClipboard) {
        this.restoreClipboard = restoreClipboard;
    }

    public boolean showStartWarning() {
        return showStartWarning;
    }

    public void setShowStartWarning(boolean showStartWarning) {
        this.showStartWarning = showStartWarning;
    }

    public String uiLanguage() {
        return uiLanguage;
    }

    public void setUiLanguage(String uiLanguage) {
        this.uiLanguage = "en".equalsIgnoreCase(uiLanguage) ? "en" : "zh-CN";
    }

    public AntiSpamSettings antiSpamSettings() {
        return antiSpamSettings;
    }

    public void setAntiSpamSettings(AntiSpamSettings antiSpamSettings) {
        this.antiSpamSettings = antiSpamSettings == null ? new AntiSpamSettings() : antiSpamSettings;
    }

    public SendingMode sendingMode() {
        return sendingMode;
    }

    public void setSendingMode(SendingMode sendingMode) {
        this.sendingMode = sendingMode == null ? SendingMode.CLIPBOARD : sendingMode;
    }

    public boolean disclaimerAccepted() {
        return disclaimerAccepted;
    }

    public void setDisclaimerAccepted(boolean disclaimerAccepted) {
        this.disclaimerAccepted = disclaimerAccepted;
    }

    public Script startScript() {
        return startScript;
    }

    public void setStartScript(Script startScript) {
        this.startScript = startScript;
    }

    public Script beforeEachScript() {
        return beforeEachScript;
    }

    public void setBeforeEachScript(Script beforeEachScript) {
        this.beforeEachScript = beforeEachScript;
    }

    public Script endScript() {
        return endScript;
    }

    public void setEndScript(Script endScript) {
        this.endScript = endScript;
    }

    public AppSettings withDisclaimerAccepted(boolean accepted) {
        AppSettings copy = new AppSettings();
        copy.mode = this.mode;
        copy.fixedText = this.fixedText;
        copy.entries = new ArrayList<>(this.entries);
        copy.intervalMillis = this.intervalMillis;
        copy.minimizeOnStart = this.minimizeOnStart;
        copy.restoreClipboard = this.restoreClipboard;
        copy.showStartWarning = this.showStartWarning;
        copy.uiLanguage = this.uiLanguage;
        copy.antiSpamSettings = this.antiSpamSettings;
        copy.sendingMode = this.sendingMode;
        copy.disclaimerAccepted = accepted;
        copy.startScript = this.startScript;
        copy.beforeEachScript = this.beforeEachScript;
        copy.endScript = this.endScript;
        return copy;
    }
}
