package io.github.textmacro.automation;

import com.github.kwhat.jnativehook.GlobalScreen;
import com.github.kwhat.jnativehook.NativeHookException;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import com.github.kwhat.jnativehook.keyboard.NativeKeyListener;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class GlobalHotkeyService implements NativeKeyListener, AutoCloseable {
    private final Runnable startAction;
    private final Runnable stopAction;
    private final Set<Integer> pressedKeys = new HashSet<>();
    private volatile boolean registered;

    public GlobalHotkeyService(Runnable startAction, Runnable stopAction) {
        this.startAction = Objects.requireNonNull(startAction, "startAction");
        this.stopAction = Objects.requireNonNull(stopAction, "stopAction");
    }

    public synchronized void start() throws NativeHookException {
        if (registered) {
            return;
        }
        Logger logger = Logger.getLogger(GlobalScreen.class.getPackage().getName());
        logger.setLevel(Level.OFF);
        logger.setUseParentHandlers(false);
        GlobalScreen.registerNativeHook();
        GlobalScreen.addNativeKeyListener(this);
        registered = true;
    }

    public boolean isRegistered() {
        return registered;
    }

    @Override
    public synchronized void nativeKeyPressed(NativeKeyEvent event) {
        if (!pressedKeys.add(event.getKeyCode())) {
            return;
        }
        if (event.getKeyCode() == NativeKeyEvent.VC_INSERT) {
            startAction.run();
        } else if (event.getKeyCode() == NativeKeyEvent.VC_END) {
            stopAction.run();
        }
    }

    @Override
    public synchronized void nativeKeyReleased(NativeKeyEvent event) {
        pressedKeys.remove(event.getKeyCode());
    }

    @Override
    public void nativeKeyTyped(NativeKeyEvent event) {
    }

    @Override
    public synchronized void close() {
        if (!registered) {
            return;
        }
        GlobalScreen.removeNativeKeyListener(this);
        try {
            GlobalScreen.unregisterNativeHook();
        } catch (NativeHookException ignored) {
            // The native hook may already be unavailable during JVM shutdown.
        }
        pressedKeys.clear();
        registered = false;
    }
}
