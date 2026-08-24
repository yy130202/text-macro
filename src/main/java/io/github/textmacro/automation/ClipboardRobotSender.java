package io.github.textmacro.automation;

import io.github.textmacro.model.AntiSpamSettings;
import java.awt.AWTException;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.event.KeyEvent;
import java.util.Locale;

public final class ClipboardRobotSender implements MessageSender {
    private static final int CLIPBOARD_RETRIES = 5;
    private static final int PASTE_SETTLE_MILLIS = 20;
    private static final int RESTORE_SETTLE_MILLIS = 25;
    private static final int ENTER_SETTLE_MILLIS = 15;

    private final Robot robot;
    private final Clipboard clipboard;
    private final int pasteModifierKey;
    private final AntiSpamTransformer transformer;
    private String cachedText;
    private StringSelection cachedSelection;
    private AntiSpamSettings antiSpamSettings;

    public ClipboardRobotSender() throws AWTException {
        robot = new Robot();
        robot.setAutoDelay(0);
        robot.setAutoWaitForIdle(false);
        clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
        pasteModifierKey = isMac() ? KeyEvent.VK_META : KeyEvent.VK_CONTROL;
        transformer = new AntiSpamTransformer();
    }

    public void setAntiSpamSettings(AntiSpamSettings settings) {
        this.antiSpamSettings = settings;
    }

    @Override
    public synchronized void send(String text, boolean restoreClipboard) throws Exception {
        System.err.println("[DEBUG] ClipboardRobotSender.send: start, text length=" + text.length() + ", restore=" + restoreClipboard);
        // 应用反反刷屏转换
        if (antiSpamSettings != null) {
            text = transformer.transform(text, antiSpamSettings);
            System.err.println("[DEBUG] ClipboardRobotSender.send: after anti-spam transform, length=" + text.length());
        }
        if (Thread.currentThread().isInterrupted()) {
            System.err.println("[DEBUG] ClipboardRobotSender.send: interrupted before start");
            throw new InterruptedException("Sending was cancelled.");
        }

        Transferable previousContents = restoreClipboard ? readClipboard() : null;
        System.err.println("[DEBUG] ClipboardRobotSender.send: clipboard read complete");
        setClipboard(selectionFor(text));
        System.err.println("[DEBUG] ClipboardRobotSender.send: clipboard set complete");

        robot.keyPress(pasteModifierKey);
        robot.keyPress(KeyEvent.VK_V);
        robot.keyRelease(KeyEvent.VK_V);
        robot.keyRelease(pasteModifierKey);
        robot.delay(PASTE_SETTLE_MILLIS);
        System.err.println("[DEBUG] ClipboardRobotSender.send: paste complete");

        if (Thread.currentThread().isInterrupted()) {
            System.err.println("[DEBUG] ClipboardRobotSender.send: interrupted after paste");
            restore(previousContents);
            throw new InterruptedException("Sending was cancelled.");
        }

        robot.keyPress(KeyEvent.VK_ENTER);
        robot.keyRelease(KeyEvent.VK_ENTER);
        robot.delay(ENTER_SETTLE_MILLIS);
        System.err.println("[DEBUG] ClipboardRobotSender.send: enter complete");

        if (previousContents != null) {
            robot.delay(RESTORE_SETTLE_MILLIS);
            restore(previousContents);
            System.err.println("[DEBUG] ClipboardRobotSender.send: clipboard restored");
        }
        System.err.println("[DEBUG] ClipboardRobotSender.send: all done");
    }

    private StringSelection selectionFor(String text) {
        if (!text.equals(cachedText)) {
            cachedText = text;
            cachedSelection = new StringSelection(text);
        }
        return cachedSelection;
    }

    private Transferable readClipboard() throws InterruptedException {
        for (int attempt = 0; attempt < CLIPBOARD_RETRIES; attempt++) {
            try {
                return clipboard.getContents(null);
            } catch (IllegalStateException exception) {
                if (attempt < CLIPBOARD_RETRIES - 1) {
                    Thread.sleep(30L);
                }
            }
        }
        return null;
    }

    private void setClipboard(Transferable contents) throws InterruptedException {
        IllegalStateException lastFailure = null;
        for (int attempt = 0; attempt < CLIPBOARD_RETRIES; attempt++) {
            try {
                clipboard.setContents(contents, null);
                Thread.sleep(5L);
                return;
            } catch (IllegalStateException exception) {
                lastFailure = exception;
                if (attempt < CLIPBOARD_RETRIES - 1) {
                    Thread.sleep(30L);
                }
            }
        }
        throw lastFailure == null ? new IllegalStateException("Clipboard unavailable.") : lastFailure;
    }

    private void restore(Transferable previousContents) throws InterruptedException {
        if (previousContents != null) {
            setClipboard(previousContents);
        }
    }

    private boolean isMac() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");
    }
}
