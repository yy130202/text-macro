package io.github.textmacro.ui;

import io.github.textmacro.model.AppSettings;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RandomListTableModelTest {
    @Test
    void importsMultilineTextWithoutBuildingAnIntermediateLineList() {
        RandomListTableModel model = new RandomListTableModel(
                List.of(),
                UiLanguage.ZH_CN,
                () -> {
                },
                () -> {
                }
        );

        RandomListTableModel.AddResult result =
                model.addMultilineText("中文\n\nEnglish\n日本語");

        assertEquals(3, result.added());
        assertFalse(result.limitReached());
        assertEquals(3, model.getRowCount());
    }

    @Test
    void rejectsAnEntryBeyondTheBoundedCapacity() {
        AtomicBoolean limitReported = new AtomicBoolean();
        RandomListTableModel model = new RandomListTableModel(
                List.of(),
                UiLanguage.ZH_CN,
                () -> {
                },
                () -> limitReported.set(true)
        );

        RandomListTableModel.AddResult result =
                model.add("x".repeat(AppSettings.MAX_RANDOM_ENTRY_CHARS + 1));

        assertEquals(0, result.added());
        assertTrue(result.limitReached());
        assertTrue(limitReported.get());
        assertEquals(0, model.totalCharacters());
    }
}
