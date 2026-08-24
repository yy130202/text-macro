package io.github.textmacro.automation;

import com.github.houbb.opencc4j.util.ZhConverterUtil;
import io.github.textmacro.model.AntiSpamSettings;

import java.security.SecureRandom;
import java.util.Random;

public final class AntiSpamTransformer {
    private static final String CIRCLED_DIGITS = "①②③④⑤⑥⑦⑧⑨⑩";
    private static final String CIRCLED_UPPER = "ⒶⒷⒸⒹⒺⒻⒼⒽⒾⒿⓀⓁⓂⓃⓄⓅⓆⓇⓈⓉⓊⓋⓌⓍⓎⓏ";
    private static final String CIRCLED_LOWER = "ⓐⓑⓒⓓⓔⓕⓖⓗⓘⓙⓚⓛⓜⓝⓞⓟⓠⓡⓢⓣⓤⓥⓦⓧⓨⓩ";
    private static final String RANDOM_CHARS = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private final Random random = new SecureRandom();

    public String transform(String text, AntiSpamSettings settings) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        String result = text;

        // 1. 数字转换
        if (settings.isDigitBypass()) {
            result = digitBypass(result);
        }

        // 2. 简体转繁体
        if (settings.isToTraditionalChinese()) {
            result = toTraditional(result);
        }

        // 3. 英文转圆圈
        if (settings.isEnglishToCircled()) {
            result = englishToCircled(result);
        }

        // 4. 星号分割
        if (settings.isStarSeparator()) {
            result = starSeparator(result);
        }

        // 5. 随机后缀
        if (settings.isRandomSuffix()) {
            String suffix = generateRandomSuffix(
                settings.getRandomSuffixLength(),
                settings.isRandomSuffixAffectedByDigit(),
                settings.isRandomSuffixAffectedByEnglish()
            );
            result = result + "[" + suffix + "]";
        }

        return result;
    }

    private String digitBypass(String text) {
        char[] chars = text.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            char c = chars[i];
            if (c >= '0' && c <= '9') {
                int digit = c - '0';
                if (digit == 0) {
                    return buildWithDigitBypass(text, i);
                } else if (digit <= 10) {
                    return buildWithDigitBypass(text, i);
                }
            }
        }
        return text;
    }

    private String buildWithDigitBypass(String text, int firstDigitIndex) {
        char[] chars = text.toCharArray();
        StringBuilder result = new StringBuilder(text.length());
        for (int i = 0; i < chars.length; i++) {
            char c = chars[i];
            if (c >= '0' && c <= '9') {
                int digit = c - '0';
                if (digit == 0) {
                    result.append('⓪');
                } else {
                    result.append(CIRCLED_DIGITS.charAt(digit - 1));
                }
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    private String toTraditional(String text) {
        try {
            return ZhConverterUtil.toTraditional(text);
        } catch (Exception e) {
            return text;
        }
    }

    private String englishToCircled(String text) {
        char[] chars = text.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            char c = chars[i];
            if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')) {
                return buildWithEnglishToCircled(text, i);
            }
        }
        return text;
    }

    private String buildWithEnglishToCircled(String text, int firstLetterIndex) {
        char[] chars = text.toCharArray();
        StringBuilder result = new StringBuilder(text.length());
        for (char c : chars) {
            if (c >= 'A' && c <= 'Z') {
                result.append(CIRCLED_UPPER.charAt(c - 'A'));
            } else if (c >= 'a' && c <= 'z') {
                result.append(CIRCLED_LOWER.charAt(c - 'a'));
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    private String starSeparator(String text) {
        if (text.isEmpty()) {
            return text;
        }
        char[] chars = text.toCharArray();
        if (chars.length == 1) {
            return text;
        }
        char[] result = new char[chars.length * 2 - 1];
        result[0] = chars[0];
        for (int i = 1; i < chars.length; i++) {
            result[i * 2 - 1] = '*';
            result[i * 2] = chars[i];
        }
        return new String(result);
    }

    private String generateRandomSuffix(int length, boolean affectedByDigit, boolean affectedByEnglish) {
        StringBuilder suffix = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            char c = RANDOM_CHARS.charAt(random.nextInt(RANDOM_CHARS.length()));

            if (affectedByDigit && c >= '0' && c <= '9') {
                int digit = c - '0';
                if (digit == 0) {
                    suffix.append('⓪');
                } else {
                    suffix.append(CIRCLED_DIGITS.charAt(digit - 1));
                }
            } else if (affectedByEnglish && c >= 'A' && c <= 'Z') {
                suffix.append(CIRCLED_UPPER.charAt(c - 'A'));
            } else if (affectedByEnglish && c >= 'a' && c <= 'z') {
                suffix.append(CIRCLED_LOWER.charAt(c - 'a'));
            } else {
                suffix.append(c);
            }
        }
        return suffix.toString();
    }
}
