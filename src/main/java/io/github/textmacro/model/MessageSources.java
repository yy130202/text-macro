package io.github.textmacro.model;

public final class MessageSources {
    private MessageSources() {
    }

    public static MessageSource from(SendPlan plan) {
        return plan.mode() == SendMode.FIXED
                ? new FixedMessageSource(plan.fixedText())
                : new RandomMessageSource(plan.randomMessages());
    }
}
