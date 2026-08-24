package io.github.textmacro.model;

import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

public final class RandomMessageSource implements MessageSource {
    private final List<String> messages;
    private final RandomGenerator random;
    private int previousIndex = -1;

    public RandomMessageSource(List<String> messages) {
        this(messages, RandomGenerator.getDefault());
    }

    RandomMessageSource(List<String> messages, RandomGenerator random) {
        this.messages = List.copyOf(Objects.requireNonNull(messages, "messages"));
        this.random = Objects.requireNonNull(random, "random");
        if (this.messages.size() < 2) {
            throw new IllegalArgumentException("At least two distinct messages are required.");
        }
    }

    @Override
    public synchronized String next() {
        int index;
        if (previousIndex < 0) {
            index = random.nextInt(messages.size());
        } else {
            index = random.nextInt(messages.size() - 1);
            if (index >= previousIndex) {
                index++;
            }
        }
        previousIndex = index;
        return messages.get(index);
    }
}
