package io.github.textmacro.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SendPlanTest {
    @Test
    void keepsOnlyDistinctEnabledRandomMessages() {
        AppSettings settings = new AppSettings();
        settings.setMode(SendMode.RANDOM);
        settings.setEntries(List.of(
                new MacroEntry(true, "甲"),
                new MacroEntry(true, "甲"),
                new MacroEntry(false, "乙"),
                new MacroEntry(true, "丙"),
                new MacroEntry(true, " ")
        ));

        SendPlan plan = SendPlan.from(settings);

        assertEquals(List.of("甲", "丙"), plan.randomMessages());
    }

    @Test
    void directConstructionAlsoRemovesDuplicateAndBlankMessages() {
        SendPlan plan = new SendPlan(
                SendMode.RANDOM,
                "",
                List.of("甲", "甲", " ", "乙"),
                1L,
                true
        );

        assertEquals(List.of("甲", "乙"), plan.randomMessages());
        assertEquals(1L, plan.intervalMillis());
    }

    @Test
    void rejectsRandomPlanWithFewerThanTwoDistinctEnabledMessages() {
        AppSettings settings = new AppSettings();
        settings.setMode(SendMode.RANDOM);
        settings.setEntries(List.of(
                new MacroEntry(true, "same"),
                new MacroEntry(true, "same")
        ));

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> SendPlan.from(settings)
        );
        assertEquals("random.tooFew", error.getMessage());
    }

    @Test
    void rejectsBlankFixedMessage() {
        AppSettings settings = new AppSettings();
        settings.setMode(SendMode.FIXED);
        settings.setFixedText("  \n ");

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> SendPlan.from(settings)
        );
        assertEquals("fixed.empty", error.getMessage());
    }
}
