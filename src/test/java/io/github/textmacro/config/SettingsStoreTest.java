package io.github.textmacro.config;

import io.github.textmacro.model.AppSettings;
import io.github.textmacro.model.MacroEntry;
import io.github.textmacro.model.SendMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsStoreTest {
    @TempDir
    Path tempDirectory;

    @Test
    void roundTripsUnicodeAndPreferences() throws Exception {
        SettingsStore store = new SettingsStore(tempDirectory.resolve("config.properties"));
        AppSettings expected = new AppSettings();
        expected.setMode(SendMode.RANDOM);
        expected.setFixedText("中文\nEnglish\nالعربية");
        expected.setEntries(List.of(
                new MacroEntry(true, "こんにちは"),
                new MacroEntry(false, "안녕하세요")
        ));
        expected.setIntervalMillis(1_750L);
        expected.setMinimizeOnStart(false);
        expected.setRestoreClipboard(false);
        expected.setShowStartWarning(false);
        expected.setUiLanguage("en");

        store.save(expected);
        AppSettings actual = store.load();

        assertEquals(SendMode.RANDOM, actual.mode());
        assertEquals(expected.fixedText(), actual.fixedText());
        assertEquals(expected.entries(), actual.entries());
        assertEquals(1_750L, actual.intervalMillis());
        assertFalse(actual.minimizeOnStart());
        assertFalse(actual.restoreClipboard());
        assertFalse(actual.showStartWarning());
        assertEquals("en", actual.uiLanguage());
        assertTrue(store.configFile().toFile().isFile());
    }

    @Test
    void clampsUntrustedEntryCountBeforeAllocating() throws Exception {
        Path config = tempDirectory.resolve("untrusted.properties");
        Files.writeString(config, "entryCount=2147483647\n");
        SettingsStore store = new SettingsStore(config);

        AppSettings settings = store.load();

        assertEquals(AppSettings.MAX_RANDOM_ENTRIES, settings.entries().size());
    }
}
