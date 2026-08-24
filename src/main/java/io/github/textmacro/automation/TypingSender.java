package io.github.textmacro.automation;

import io.github.textmacro.model.AntiSpamSettings;

import java.awt.*;
import java.awt.event.KeyEvent;

public final class TypingSender implements MessageSender {
    private final Robot robot;
    private final AntiSpamTransformer transformer;
    private AntiSpamSettings antiSpamSettings;

    public TypingSender() throws AWTException {
        this.robot = new Robot();
        this.robot.setAutoDelay(0);
        this.robot.setAutoWaitForIdle(false);
        this.transformer = new AntiSpamTransformer();
    }

    public void setAntiSpamSettings(AntiSpamSettings settings) {
        this.antiSpamSettings = settings;
    }

    @Override
    public void send(String text, boolean restoreClipboard) throws Exception {
        // 应用反反刷屏转换
        if (antiSpamSettings != null) {
            text = transformer.transform(text, antiSpamSettings);
        }

        for (char c : text.toCharArray()) {
            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException("Sending was cancelled.");
            }
            typeChar(c);
        }
        pressEnter();
    }

    private void typeChar(char c) {
        if (c == '\n') {
            return;
        }

        boolean isUpperCase = Character.isUpperCase(c);
        boolean needsShift = isUpperCase || isShiftChar(c);

        int keyCode = getKeyCode(c);
        if (keyCode == KeyEvent.VK_UNDEFINED) {
            return;
        }

        if (needsShift) {
            robot.keyPress(KeyEvent.VK_SHIFT);
        }

        robot.keyPress(keyCode);
        robot.keyRelease(keyCode);

        if (needsShift) {
            robot.keyRelease(KeyEvent.VK_SHIFT);
        }
    }

    private void pressEnter() {
        robot.keyPress(KeyEvent.VK_ENTER);
        robot.delay(5);
        robot.keyRelease(KeyEvent.VK_ENTER);
    }

    private boolean isShiftChar(char c) {
        return switch (c) {
            case '~', '!', '@', '#', '$', '%', '^', '&', '*', '(', ')', '_', '+',
                 '{', '}', '|', ':', '"', '<', '>', '?' -> true;
            default -> false;
        };
    }

    private int getKeyCode(char c) {
        char lower = Character.toLowerCase(c);

        // 字母
        if (lower >= 'a' && lower <= 'z') {
            return KeyEvent.VK_A + (lower - 'a');
        }

        // 数字
        if (c >= '0' && c <= '9') {
            return KeyEvent.VK_0 + (c - '0');
        }

        // 特殊字符映射
        return switch (c) {
            case ' ' -> KeyEvent.VK_SPACE;
            case '`', '~' -> KeyEvent.VK_BACK_QUOTE;
            case '-', '_' -> KeyEvent.VK_MINUS;
            case '=', '+' -> KeyEvent.VK_EQUALS;
            case '[', '{' -> KeyEvent.VK_OPEN_BRACKET;
            case ']', '}' -> KeyEvent.VK_CLOSE_BRACKET;
            case '\\', '|' -> KeyEvent.VK_BACK_SLASH;
            case ';', ':' -> KeyEvent.VK_SEMICOLON;
            case '\'', '"' -> KeyEvent.VK_QUOTE;
            case ',', '<' -> KeyEvent.VK_COMMA;
            case '.', '>' -> KeyEvent.VK_PERIOD;
            case '/', '?' -> KeyEvent.VK_SLASH;
            case '!', '@', '#', '$', '%', '^', '&', '*', '(', ')' ->
                getShiftNumberKey(c);
            default -> KeyEvent.VK_UNDEFINED;
        };
    }

    private int getShiftNumberKey(char c) {
        return switch (c) {
            case '!', '1' -> KeyEvent.VK_1;
            case '@', '2' -> KeyEvent.VK_2;
            case '#', '3' -> KeyEvent.VK_3;
            case '$', '4' -> KeyEvent.VK_4;
            case '%', '5' -> KeyEvent.VK_5;
            case '^', '6' -> KeyEvent.VK_6;
            case '&', '7' -> KeyEvent.VK_7;
            case '*', '8' -> KeyEvent.VK_8;
            case '(', '9' -> KeyEvent.VK_9;
            case ')', '0' -> KeyEvent.VK_0;
            default -> KeyEvent.VK_UNDEFINED;
        };
    }
}
