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

        // 首次启动显示免责声明
        if (!settings.disclaimerAccepted()) {
            int result = showDisclaimer();
            if (result != JOptionPane.YES_OPTION) {
                System.exit(0);
                return;
            }
            settings = settings.withDisclaimerAccepted(true);
            try {
                settingsStore.save(settings);
            } catch (IOException e) {
                System.err.println("Failed to save disclaimer acceptance: " + e.getMessage());
            }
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

    private static int showDisclaimer() {
        String disclaimer = "【免责声明】\n\n" +
                "本软件仅供学习和研究使用，严禁用于任何违法用途。\n\n" +
                "使用本软件即表示您同意以下条款：\n\n" +
                "1. 本软件仅用于合法的自动化测试和效率提升目的\n" +
                "2. 严禁将本软件用于垃圾信息发送、骚扰、诈骗等违法行为\n" +
                "3. 请于下载后的 24 小时内删除，如需继续使用请自行承担风险\n" +
                "4. 使用本软件造成的任何后果由使用者自行承担\n" +
                "5. 开发者不对使用本软件产生的任何问题负责\n\n" +
                "请谨慎使用，遵守当地法律法规和平台使用规则。\n\n" +
                "是否同意以上条款并继续使用？";

        return JOptionPane.showConfirmDialog(
                null,
                disclaimer,
                "yy扣字v1 - 免责声明",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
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
