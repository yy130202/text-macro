package io.github.textmacro.automation;

import io.github.textmacro.model.AntiSpamSettings;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AntiSpamTransformerTest {
    private final AntiSpamTransformer transformer = new AntiSpamTransformer();

    @Test
    void testDigitBypass() {
        AntiSpamSettings settings = new AntiSpamSettings();
        settings.setDigitBypass(true);

        String result = transformer.transform("Hello 123", settings);
        assertTrue(result.contains("①②③"));
        assertFalse(result.contains("123"));
    }

    @Test
    void testTraditionalChinese() {
        AntiSpamSettings settings = new AntiSpamSettings();
        settings.setToTraditionalChinese(true);

        String result = transformer.transform("国家", settings);
        assertEquals("國家", result);
    }

    @Test
    void testEnglishToCircled() {
        AntiSpamSettings settings = new AntiSpamSettings();
        settings.setEnglishToCircled(true);

        String result = transformer.transform("ABC abc", settings);
        assertTrue(result.contains("Ⓐ"));
        assertTrue(result.contains("Ⓑ"));
        assertTrue(result.contains("Ⓒ"));
        assertTrue(result.contains("ⓐ"));
        assertTrue(result.contains("ⓑ"));
        assertTrue(result.contains("ⓒ"));
    }

    @Test
    void testStarSeparator() {
        AntiSpamSettings settings = new AntiSpamSettings();
        settings.setStarSeparator(true);

        String result = transformer.transform("Hello", settings);
        assertEquals("H*e*l*l*o", result);
    }

    @Test
    void testRandomSuffix() {
        AntiSpamSettings settings = new AntiSpamSettings();
        settings.setRandomSuffix(true);
        settings.setRandomSuffixLength(10);

        String result = transformer.transform("Hello", settings);
        assertTrue(result.startsWith("Hello["));
        assertTrue(result.endsWith("]"));
        assertTrue(result.length() > "Hello[]".length());
    }

    @Test
    void testMultipleTransforms() {
        AntiSpamSettings settings = new AntiSpamSettings();
        settings.setDigitBypass(true);
        settings.setEnglishToCircled(true);
        settings.setStarSeparator(true);

        String result = transformer.transform("A1", settings);
        assertTrue(result.contains("Ⓐ"));
        assertTrue(result.contains("①"));
        assertTrue(result.contains("*"));
    }

    @Test
    void testNoTransform() {
        AntiSpamSettings settings = new AntiSpamSettings();

        String result = transformer.transform("Hello 123", settings);
        assertEquals("Hello 123", result);
    }

    @Test
    void testEmptyString() {
        AntiSpamSettings settings = new AntiSpamSettings();
        settings.setDigitBypass(true);

        String result = transformer.transform("", settings);
        assertEquals("", result);
    }
}
