package io.github.textmacro.app;

import com.formdev.flatlaf.FlatLightLaf;
import com.github.kwhat.jnativehook.NativeHookException;
import io.github.textmacro.automation.AutomationEngine;
import io.github.textmacro.automation.ClipboardRobotSender;
import io.github.textmacro.automation.GlobalHotkeyService;
import io.github.textmacro.automation.MessageSender;
import io.github.textmacro.automation.TypingSender;
import io.github.textmacro.config.SettingsStore;
import io.github.textmacro.model.AppSettings;
import io.github.textmacro.model.SendingMode;
import io.github.textmacro.ui.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.AWTException;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.util.Arrays;
import java.util.Set;

public final class TextMacroApplication {
    private TextMacroApplication() {
    }

    public static void main(String[] args) {
        System.setProperty("file.encoding", "UTF-8");
        FlatLightLaf.setup();
        UIManager.put("defaultFont", chooseFont());
        UIManager.put("Component.arc", 6);
        UIManager.put("Button.arc", 6);
        UIManager.put("TextComponent.arc", 4);
        SwingUtilities.invokeLater(TextMacroApplication::startApplication);
    }

    private static void startApplication() {
        SettingsStore settingsStore = new SettingsStore();
        AppSettings settings;
        String loadWarning = null;
        try {
            settings = settingsStore.load();
        } catch (IOException exception) {
            settings = new AppSettings();
            loadWarning = "配置文件无法读取，已使用默认设置：\n" + readableMessage(exception);
        }

        MessageSender sender;
        try {
            if (settings.sendingMode() == SendingMode.TYPING) {
                TypingSender typingSender = new TypingSender();
                typingSender.setAntiSpamSettings(settings.antiSpamSettings());
                sender = typingSender;
            } else {
                ClipboardRobotSender clipboardSender = new ClipboardRobotSender();
                clipboardSender.setAntiSpamSettings(settings.antiSpamSettings());
                sender = clipboardSender;
            }
        } catch (AWTException | SecurityException exception) {
            JOptionPane.showMessageDialog(
                    null,
                    "无法初始化键盘自动化：\n" + readableMessage(exception),
                    "文本发送助手",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        AutomationEngine engine = new AutomationEngine(sender);
        MainFrame frame = new MainFrame(settingsStore, settings, engine, sender);

        GlobalHotkeyService hotkeys = new GlobalHotkeyService(
                frame::requestStartFromHotkey,
                frame::requestStopFromHotkey
        );

        frame.setCloseAction(() -> {
            hotkeys.close();
            engine.close();
            // 退出时自动保存配置
            try {
                settingsStore.save(frame.getCurrentSettings());
            } catch (IOException e) {
                // 静默失败，不打断关闭流程
                System.err.println("Failed to save settings on exit: " + e.getMessage());
            }
            frame.dispose();
        });
        frame.setVisible(true);

        try {
            hotkeys.start();
            frame.setHotkeysAvailable(true);
        } catch (NativeHookException | SecurityException exception) {
            frame.setHotkeysAvailable(false);
        }

        if (loadWarning != null) {
            JOptionPane.showMessageDialog(
                    frame,
                    loadWarning,
                    "文本发送助手",
                    JOptionPane.WARNING_MESSAGE
            );
        }
    }

    private static Font chooseFont() {
        Set<String> availableFonts = Set.copyOf(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()
        ));
        for (String family : ListHolder.PREFERRED_FONTS) {
            if (availableFonts.contains(family)) {
                return new Font(family, Font.PLAIN, 13);
            }
        }
        return new Font(Font.SANS_SERIF, Font.PLAIN, 13);
    }

    private static String readableMessage(Throwable error) {
        String message = error.getMessage();
        return message == null || message.isBlank()
                ? error.getClass().getSimpleName()
                : message;
    }

    private static final class ListHolder {
        private static final String[] PREFERRED_FONTS = {
                "Microsoft YaHei UI",
                "Segoe UI",
                "Noto Sans CJK SC",
                Font.SANS_SERIF
        };
    }
}
