package io.github.textmacro.model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AppSettingsTest {
    @Test
    void boundsFixedTextLength() {
        AppSettings settings = new AppSettings();

        settings.setFixedText("x".repeat(AppSettings.MAX_FIXED_TEXT_CHARS + 100));

        assertEquals(AppSettings.MAX_FIXED_TEXT_CHARS, settings.fixedText().length());
    }

    @Test
    void boundsEntryCountAndTotalCharacters() {
        AppSettings settings = new AppSettings();
        List<MacroEntry> entries = new ArrayList<>();
        String fullEntry = "x".repeat(AppSettings.MAX_RANDOM_ENTRY_CHARS);
        int entriesToFillTotal =
                AppSettings.MAX_RANDOM_TOTAL_CHARS / AppSettings.MAX_RANDOM_ENTRY_CHARS;
        for (int index = 0; index < entriesToFillTotal + 50; index++) {
            entries.add(new MacroEntry(true, fullEntry));
        }

        settings.setEntries(entries);

        assertEquals(entriesToFillTotal, settings.entries().size());
        assertEquals(
                AppSettings.MAX_RANDOM_TOTAL_CHARS,
                settings.entries().stream().mapToInt(entry -> entry.text().length()).sum()
        );
    }
}
