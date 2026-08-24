package io.github.textmacro.model;

public final class MessageSources {
    private MessageSources() {
    }

    public static MessageSource from(SendPlan plan) {
        return switch (plan.mode()) {
            case FIXED -> new FixedMessageSource(plan.fixedText());
            case RANDOM -> new RandomMessageSource(plan.randomMessages());
            case LOOP -> new LoopMessageSource(plan.randomMessages());
        };
    }

    private static final class LoopMessageSource implements MessageSource {
        private final java.util.List<String> messages;
        private int currentIndex = 0;

        LoopMessageSource(java.util.List<String> messages) {
            this.messages = messages;
        }

        @Override
        public synchronized String next() {
            String message = messages.get(currentIndex);
            currentIndex = (currentIndex + 1) % messages.size();
            return message;
        }
    }
}
