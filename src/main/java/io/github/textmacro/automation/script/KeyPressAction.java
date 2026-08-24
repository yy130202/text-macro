package io.github.textmacro.automation.script;

import java.awt.Robot;
import java.awt.event.KeyEvent;

/**
 * 按键动作 - 模拟按下指定按键
 */
public class KeyPressAction implements ScriptAction {
    private final int keyCode;
    private final String keyName;
    private final int delayMs;
    private Robot robot;

    public KeyPressAction(int keyCode, String keyName) {
        this(keyCode, keyName, 50);
    }

    public KeyPressAction(int keyCode, String keyName, int delayMs) {
        this.keyCode = keyCode;
        this.keyName = keyName;
        this.delayMs = delayMs;
        try {
            this.robot = new Robot();
            this.robot.setAutoDelay(5);
        } catch (Exception e) {
            throw new RuntimeException("无法创建Robot实例", e);
        }
    }

    @Override
    public void execute() throws Exception {
        robot.keyPress(keyCode);
        Thread.sleep(delayMs);
        robot.keyRelease(keyCode);
        Thread.sleep(delayMs);
    }

    @Override
    public String getDescription() {
        return "按键: " + keyName;
    }

    /**
     * 从字符串解析按键代码
     */
    public static KeyPressAction fromString(String keyStr) {
        keyStr = keyStr.trim().toUpperCase();

        // 特殊键映射
        switch (keyStr) {
            case "ENTER": return new KeyPressAction(KeyEvent.VK_ENTER, "Enter");
            case "TAB": return new KeyPressAction(KeyEvent.VK_TAB, "Tab");
            case "ESC": case "ESCAPE": return new KeyPressAction(KeyEvent.VK_ESCAPE, "Esc");
            case "SPACE": return new KeyPressAction(KeyEvent.VK_SPACE, "Space");
            case "BACKSPACE": return new KeyPressAction(KeyEvent.VK_BACK_SPACE, "Backspace");
            case "DELETE": return new KeyPressAction(KeyEvent.VK_DELETE, "Delete");
            case "UP": return new KeyPressAction(KeyEvent.VK_UP, "↑");
            case "DOWN": return new KeyPressAction(KeyEvent.VK_DOWN, "↓");
            case "LEFT": return new KeyPressAction(KeyEvent.VK_LEFT, "←");
            case "RIGHT": return new KeyPressAction(KeyEvent.VK_RIGHT, "→");
            case "HOME": return new KeyPressAction(KeyEvent.VK_HOME, "Home");
            case "END": return new KeyPressAction(KeyEvent.VK_END, "End");
            case "PAGEUP": return new KeyPressAction(KeyEvent.VK_PAGE_UP, "PageUp");
            case "PAGEDOWN": return new KeyPressAction(KeyEvent.VK_PAGE_DOWN, "PageDown");
        }

        // F1-F12
        if (keyStr.matches("F\\d+")) {
            int fNum = Integer.parseInt(keyStr.substring(1));
            if (fNum >= 1 && fNum <= 12) {
                int keyCode = KeyEvent.VK_F1 + (fNum - 1);
                return new KeyPressAction(keyCode, "F" + fNum);
            }
        }

        // 单个字符
        if (keyStr.length() == 1) {
            char c = keyStr.charAt(0);
            if (c >= 'A' && c <= 'Z') {
                int keyCode = KeyEvent.VK_A + (c - 'A');
                return new KeyPressAction(keyCode, String.valueOf(c));
            }
            if (c >= '0' && c <= '9') {
                int keyCode = KeyEvent.VK_0 + (c - '0');
                return new KeyPressAction(keyCode, String.valueOf(c));
            }
        }

        throw new IllegalArgumentException("不支持的按键: " + keyStr);
    }
}
