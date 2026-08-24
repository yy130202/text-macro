package io.github.textmacro.model;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RandomMessageSourceTest {
    @Test
    void neverReturnsTheSameMessageTwiceInARow() {
        RandomMessageSource source = new RandomMessageSource(
                List.of("中文", "English", "日本語", "العربية"),
                RandomGenerator.of("L64X128MixRandom")
        );

        Set<String> seen = new HashSet<>();
        String previous = source.next();
        seen.add(previous);
        for (int index = 0; index < 2_000; index++) {
            String current = source.next();
            assertNotEquals(previous, current);
            seen.add(current);
            previous = current;
        }

        assertEquals(4, seen.size());
    }

    @Test
    void requiresAtLeastTwoMessages() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new RandomMessageSource(List.of("only one"))
        );
    }
}
