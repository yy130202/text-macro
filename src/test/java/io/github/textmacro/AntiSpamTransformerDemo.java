package io.github.textmacro;

import io.github.textmacro.model.AntiSpamSettings;
import io.github.textmacro.automation.AntiSpamTransformer;

public class AntiSpamTransformerDemo {
    public static void main(String[] args) throws Exception {
        System.out.println("=== 反反刷屏器功能演示 ===\n");

        String testText = "Hello World 123 你好世界";
        System.out.println("原始文本: " + testText);
        System.out.println();

        AntiSpamTransformer transformer = new AntiSpamTransformer();

        // 测试1: 数字Bypass
        System.out.println("--- 测试1: 数字Bypass ---");
        AntiSpamSettings settings1 = new AntiSpamSettings();
        settings1.setDigitBypass(true);
        String result1 = transformer.transform(testText, settings1);
        System.out.println("结果: " + result1);
        System.out.println();

        // 测试2: 中文转繁体
        System.out.println("--- 测试2: 中文转繁体 ---");
        AntiSpamSettings settings2 = new AntiSpamSettings();
        settings2.setToTraditionalChinese(true);
        String result2 = transformer.transform(testText, settings2);
        System.out.println("结果: " + result2);
        System.out.println();

        // 测试3: 英文转圆圈字符
        System.out.println("--- 测试3: 英文转圆圈字符 ---");
        AntiSpamSettings settings3 = new AntiSpamSettings();
        settings3.setEnglishToCircled(true);
        String result3 = transformer.transform(testText, settings3);
        System.out.println("结果: " + result3);
        System.out.println();

        // 测试4: 星号分割
        System.out.println("--- 测试4: 星号分割 ---");
        AntiSpamSettings settings4 = new AntiSpamSettings();
        settings4.setStarSeparator(true);
        String result4 = transformer.transform(testText, settings4);
        System.out.println("结果: " + result4);
        System.out.println();

        // 测试5: 随机后缀
        System.out.println("--- 测试5: 随机后缀 (长度10) ---");
        AntiSpamSettings settings5 = new AntiSpamSettings();
        settings5.setRandomSuffix(true);
        settings5.setRandomSuffixLength(10);
        String result5 = transformer.transform(testText, settings5);
        System.out.println("结果: " + result5);
        System.out.println();

        // 测试6: 组合测试
        System.out.println("--- 测试6: 组合 (数字Bypass + 繁体 + 星号分割) ---");
        AntiSpamSettings settings6 = new AntiSpamSettings();
        settings6.setDigitBypass(true);
        settings6.setToTraditionalChinese(true);
        settings6.setStarSeparator(true);
        String result6 = transformer.transform(testText, settings6);
        System.out.println("结果: " + result6);
        System.out.println();

        // 测试7: 全部启用
        System.out.println("--- 测试7: 全部启用 ---");
        AntiSpamSettings settings7 = new AntiSpamSettings();
        settings7.setDigitBypass(true);
        settings7.setToTraditionalChinese(true);
        settings7.setEnglishToCircled(true);
        settings7.setStarSeparator(true);
        settings7.setRandomSuffix(true);
        settings7.setRandomSuffixLength(15);
        settings7.setRandomSuffixAffectedByDigit(true);
        settings7.setRandomSuffixAffectedByEnglish(true);
        String result7 = transformer.transform(testText, settings7);
        System.out.println("结果: " + result7);
    }
}
