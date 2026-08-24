package io.github.textmacro.automation;

import io.github.textmacro.model.AntiSpamSettings;
import java.awt.AWTException;
import java.awt.Robot;
import java.awt.event.KeyEvent;

public final class TypingRobotSender implements MessageSender {
    private static final int TYPING_DELAY_MS = 10;
    private static final int CHAR_DELAY_MS = 5;

    private final Robot robot;
    private final AntiSpamTransformer transformer;
    private AntiSpamSettings antiSpamSettings;

    public TypingRobotSender() throws AWTException {
        robot = new Robot();
        robot.setAutoDelay(TYPING_DELAY_MS);
        transformer = new AntiSpamTransformer();
    }

    public void setAntiSpamSettings(AntiSpamSettings settings) {
        this.antiSpamSettings = settings;
    }

    @Override
    public synchronized void send(String text, boolean restoreClipboard) throws Exception {
        // 应用反反刷屏转换
        if (antiSpamSettings != null) {
            text = transformer.transform(text, antiSpamSettings);
        }

        if (Thread.currentThread().isInterrupted()) {
            throw new InterruptedException("Sending was cancelled.");
        }

        // 逐字符输入
        for (char c : text.toCharArray()) {
            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException("Sending was cancelled.");
            }

            typeCharacter(c);
            robot.delay(CHAR_DELAY_MS);
        }

        // 发送回车
        robot.keyPress(KeyEvent.VK_ENTER);
        robot.keyRelease(KeyEvent.VK_ENTER);
    }

    private void typeCharacter(char c) {
        // 对于ASCII字符，使用keyPress/keyRelease
        if (c >= 32 && c <= 126) {
            typeAsciiCharacter(c);
        } else {
            // 对于非ASCII字符（中文、特殊字符等），使用Robot的keyPress with Unicode
            // 注意：Robot不直接支持Unicode输入，需要使用剪贴板辅助
            typeUnicodeCharacter(c);
        }
    }

    private void typeAsciiCharacter(char c) {
        boolean needsShift = false;
        int keyCode = 0;

        // 字母
        if (c >= 'a' && c <= 'z') {
            keyCode = KeyEvent.VK_A + (c - 'a');
        } else if (c >= 'A' && c <= 'Z') {
            keyCode = KeyEvent.VK_A + (c - 'A');
            needsShift = true;
        }
        // 数字
        else if (c >= '0' && c <= '9') {
            keyCode = KeyEvent.VK_0 + (c - '0');
        }
        // 特殊字符
        else {
            switch (c) {
                case ' ': keyCode = KeyEvent.VK_SPACE; break;
                case '!': keyCode = KeyEvent.VK_1; needsShift = true; break;
                case '@': keyCode = KeyEvent.VK_2; needsShift = true; break;
                case '#': keyCode = KeyEvent.VK_3; needsShift = true; break;
                case '$': keyCode = KeyEvent.VK_4; needsShift = true; break;
                case '%': keyCode = KeyEvent.VK_5; needsShift = true; break;
                case '^': keyCode = KeyEvent.VK_6; needsShift = true; break;
                case '&': keyCode = KeyEvent.VK_7; needsShift = true; break;
                case '*': keyCode = KeyEvent.VK_8; needsShift = true; break;
                case '(': keyCode = KeyEvent.VK_9; needsShift = true; break;
                case ')': keyCode = KeyEvent.VK_0; needsShift = true; break;
                case '-': keyCode = KeyEvent.VK_MINUS; break;
                case '_': keyCode = KeyEvent.VK_MINUS; needsShift = true; break;
                case '=': keyCode = KeyEvent.VK_EQUALS; break;
                case '+': keyCode = KeyEvent.VK_EQUALS; needsShift = true; break;
                case '[': keyCode = KeyEvent.VK_OPEN_BRACKET; break;
                case '{': keyCode = KeyEvent.VK_OPEN_BRACKET; needsShift = true; break;
                case ']': keyCode = KeyEvent.VK_CLOSE_BRACKET; break;
                case '}': keyCode = KeyEvent.VK_CLOSE_BRACKET; needsShift = true; break;
                case '\\': keyCode = KeyEvent.VK_BACK_SLASH; break;
                case '|': keyCode = KeyEvent.VK_BACK_SLASH; needsShift = true; break;
                case ';': keyCode = KeyEvent.VK_SEMICOLON; break;
                case ':': keyCode = KeyEvent.VK_SEMICOLON; needsShift = true; break;
                case '\'': keyCode = KeyEvent.VK_QUOTE; break;
                case '"': keyCode = KeyEvent.VK_QUOTE; needsShift = true; break;
                case ',': keyCode = KeyEvent.VK_COMMA; break;
                case '<': keyCode = KeyEvent.VK_COMMA; needsShift = true; break;
                case '.': keyCode = KeyEvent.VK_PERIOD; break;
                case '>': keyCode = KeyEvent.VK_PERIOD; needsShift = true; break;
                case '/': keyCode = KeyEvent.VK_SLASH; break;
                case '?': keyCode = KeyEvent.VK_SLASH; needsShift = true; break;
                case '`': keyCode = KeyEvent.VK_BACK_QUOTE; break;
                case '~': keyCode = KeyEvent.VK_BACK_QUOTE; needsShift = true; break;
                default:
                    // 无法直接输入的字符，跳过
                    return;
            }
        }

        if (keyCode != 0) {
            if (needsShift) {
                robot.keyPress(KeyEvent.VK_SHIFT);
            }
            robot.keyPress(keyCode);
            robot.keyRelease(keyCode);
            if (needsShift) {
                robot.keyRelease(KeyEvent.VK_SHIFT);
            }
        }
    }

    private void typeUnicodeCharacter(char c) {
        // Robot无法直接输入Unicode字符
        // 使用Alt+数字键盘输入（仅Windows）
        // 或者回退到剪贴板方式输入单个字符
        String str = String.valueOf(c);
        try {
            java.awt.Toolkit.getDefaultToolkit()
                .getSystemClipboard()
                .setContents(new java.awt.datatransfer.StringSelection(str), null);

            // Ctrl+V粘贴
            int pasteKey = System.getProperty("os.name", "").toLowerCase().contains("mac")
                ? KeyEvent.VK_META : KeyEvent.VK_CONTROL;
            robot.keyPress(pasteKey);
            robot.keyPress(KeyEvent.VK_V);
            robot.keyRelease(KeyEvent.VK_V);
            robot.keyRelease(pasteKey);
        } catch (Exception e) {
            // 如果失败，跳过这个字符
        }
    }
}
