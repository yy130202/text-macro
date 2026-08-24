package io.github.textmacro.model;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

public record SendPlan(
        SendMode mode,
        String fixedText,
        List<String> randomMessages,
        long intervalMillis,
        boolean restoreClipboard
) {
    public SendPlan {
        mode = Objects.requireNonNull(mode, "mode");
        fixedText = Objects.requireNonNullElse(fixedText, "");
        List<String> messages = randomMessages == null ? List.of() : randomMessages;
        LinkedHashSet<String> distinctMessages = new LinkedHashSet<>();
        for (String message : messages) {
            if (message != null && !message.isBlank()) {
                distinctMessages.add(message);
            }
        }
        randomMessages = List.copyOf(distinctMessages);
        if (intervalMillis < AppSettings.MIN_INTERVAL_MILLIS
                || intervalMillis > AppSettings.MAX_INTERVAL_MILLIS) {
            throw new IllegalArgumentException("interval");
        }
        if (mode == SendMode.FIXED && fixedText.isBlank()) {
            throw new IllegalArgumentException("fixed.empty");
        }
        if (mode == SendMode.RANDOM && randomMessages.size() < 2) {
            throw new IllegalArgumentException("random.tooFew");
        }
    }

    public static SendPlan from(AppSettings settings) {
        Objects.requireNonNull(settings, "settings");
        LinkedHashSet<String> distinctMessages = new LinkedHashSet<>();
        for (MacroEntry entry : settings.entries()) {
            if (entry.enabled() && !entry.text().isBlank()) {
                distinctMessages.add(entry.text());
            }
        }
        return new SendPlan(
                settings.mode(),
                settings.fixedText(),
                List.copyOf(distinctMessages),
                settings.intervalMillis(),
                settings.restoreClipboard()
        );
    }
}
