package io.github.textmacro.model;

import java.util.Objects;

public record MacroEntry(boolean enabled, String text) {
    public MacroEntry {
        text = Objects.requireNonNullElse(text, "");
    }

    public MacroEntry withEnabled(boolean value) {
        return new MacroEntry(value, text);
    }

    public MacroEntry withText(String value) {
        return new MacroEntry(enabled, value);
    }
}
