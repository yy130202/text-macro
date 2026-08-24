package io.github.textmacro.model;

import java.util.Objects;

public final class FixedMessageSource implements MessageSource {
    private final String message;

    public FixedMessageSource(String message) {
        this.message = Objects.requireNonNull(message, "message");
    }

    @Override
    public String next() {
        return message;
    }
}
