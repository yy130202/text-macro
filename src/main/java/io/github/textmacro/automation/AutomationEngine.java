package io.github.textmacro.automation;

import io.github.textmacro.automation.script.Script;
import io.github.textmacro.model.MessageSource;
import io.github.textmacro.model.MessageSources;
import io.github.textmacro.model.SendPlan;

import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

public final class AutomationEngine implements AutoCloseable {
    public enum State {
        STOPPED,
        COUNTDOWN,
        RUNNING
    }

    public interface Listener {
        default void onStateChanged(State state) {
        }

        default void onCountdown(int secondsRemaining) {
        }

        default void onMessageSent(long sentCount, String text) {
        }

        default void onError(Throwable error) {
        }
    }

    private static final Listener NO_OP_LISTENER = new Listener() {
    };

    private final MessageSender sender;
    private final ScheduledExecutorService executor;

    private Listener listener = NO_OP_LISTENER;
    private State state = State.STOPPED;
    private ScheduledFuture<?> scheduledTask;
    private long generation;
    private long sentCount;
    private long failedCount;
    private SendPlan activePlan;
    private MessageSource source;

    public AutomationEngine(MessageSender sender) {
        this.sender = Objects.requireNonNull(sender, "sender");
        ThreadFactory threadFactory = runnable -> {
            Thread thread = new Thread(runnable, "text-macro-automation");
            thread.setDaemon(true);
            return thread;
        };
        executor = Executors.newSingleThreadScheduledExecutor(threadFactory);
    }

    public synchronized void setListener(Listener listener) {
        this.listener = Objects.requireNonNullElse(listener, NO_OP_LISTENER);
    }

    public synchronized State state() {
        return state;
    }

    public synchronized long sentCount() {
        return sentCount;
    }

    public boolean start(SendPlan plan, int countdownSeconds) {
        Objects.requireNonNull(plan, "plan");
        if (countdownSeconds < 0) {
            throw new IllegalArgumentException("countdownSeconds");
        }

        Listener listenerSnapshot;
        long runGeneration;
        synchronized (this) {
            if (state != State.STOPPED) {
                return false;
            }
            generation++;
            runGeneration = generation;
            activePlan = plan;
            source = MessageSources.from(plan);
            sentCount = 0L;
            failedCount = 0L;
            state = countdownSeconds > 0 ? State.COUNTDOWN : State.RUNNING;
            listenerSnapshot = listener;
        }

        listenerSnapshot.onStateChanged(countdownSeconds > 0 ? State.COUNTDOWN : State.RUNNING);

        // 执行开始脚本
        if (plan.startScript() != null && !plan.startScript().isEmpty()) {
            try {
                plan.startScript().execute();
            } catch (Exception e) {
                System.err.println("开始脚本执行失败: " + e.getMessage());
                e.printStackTrace();
            }
        }

        if (countdownSeconds > 0) {
            scheduleCountdown(runGeneration, countdownSeconds);
        } else {
            scheduleSending(runGeneration);
        }
        return true;
    }

    public void stop() {
        SendPlan planSnapshot;
        Listener listenerSnapshot;
        synchronized (this) {
            if (state == State.STOPPED) {
                return;
            }
            planSnapshot = activePlan;
            generation++;
            if (scheduledTask != null) {
                scheduledTask.cancel(true);
                scheduledTask = null;
            }
            activePlan = null;
            source = null;
            state = State.STOPPED;
            listenerSnapshot = listener;
        }

        // 执行结束脚本
        if (planSnapshot != null && planSnapshot.endScript() != null && !planSnapshot.endScript().isEmpty()) {
            try {
                planSnapshot.endScript().execute();
            } catch (Exception e) {
                System.err.println("结束脚本执行失败: " + e.getMessage());
                e.printStackTrace();
            }
        }

        listenerSnapshot.onStateChanged(State.STOPPED);
    }

    private void scheduleCountdown(long runGeneration, int secondsRemaining) {
        Listener listenerSnapshot;
        synchronized (this) {
            if (!isCurrent(runGeneration, State.COUNTDOWN)) {
                return;
            }
            listenerSnapshot = listener;
            scheduledTask = executor.schedule(
                    () -> continueCountdown(runGeneration, secondsRemaining),
                    1L,
                    TimeUnit.SECONDS
            );
        }
        listenerSnapshot.onCountdown(secondsRemaining);
    }

    private void continueCountdown(long runGeneration, int previousSeconds) {
        if (previousSeconds > 1) {
            scheduleCountdown(runGeneration, previousSeconds - 1);
            return;
        }

        Listener listenerSnapshot;
        synchronized (this) {
            if (!isCurrent(runGeneration, State.COUNTDOWN)) {
                return;
            }
            state = State.RUNNING;
            listenerSnapshot = listener;
        }
        listenerSnapshot.onStateChanged(State.RUNNING);
        scheduleSending(runGeneration);
    }

    private void scheduleSending(long runGeneration) {
        synchronized (this) {
            if (!isCurrent(runGeneration, State.RUNNING)) {
                System.err.println("[DEBUG] scheduleSending: not current generation or not running");
                return;
            }
            long interval = activePlan.intervalMillis();
            System.err.println("[DEBUG] scheduleSending: starting with interval=" + interval + "ms");
            scheduledTask = executor.scheduleWithFixedDelay(
                    () -> sendOnce(runGeneration),
                    0L,
                    interval,
                    TimeUnit.MILLISECONDS
            );
        }
    }

    private void sendOnce(long runGeneration) {
        String text;
        boolean restoreClipboard;
        Script beforeEachScript;
        synchronized (this) {
            if (!isCurrent(runGeneration, State.RUNNING)) {
                System.err.println("[DEBUG] sendOnce: not current generation or not running");
                return;
            }
            text = source.next();
            restoreClipboard = activePlan.restoreClipboard();
            beforeEachScript = activePlan.beforeEachScript();
            System.err.println("[DEBUG] sendOnce: preparing to send text, length=" + text.length());
        }

        // 执行每条消息前的脚本
        if (beforeEachScript != null && !beforeEachScript.isEmpty()) {
            try {
                beforeEachScript.execute();
            } catch (Exception e) {
                System.err.println("消息前脚本执行失败: " + e.getMessage());
                e.printStackTrace();
            }
        }

        try {
            System.err.println("[DEBUG] sendOnce: calling sender.send()");
            sender.send(text, restoreClipboard);
            System.err.println("[DEBUG] sendOnce: send() completed successfully");
        } catch (InterruptedException exception) {
            System.err.println("[DEBUG] sendOnce: interrupted");
            Thread.currentThread().interrupt();
            return;
        } catch (Throwable error) {
            // 记录失败但不停止，允许继续尝试
            System.err.println("[DEBUG] sendOnce: error occurred: " + error.getMessage());
            error.printStackTrace();
            synchronized (this) {
                if (!isCurrent(runGeneration, State.RUNNING)) {
                    return;
                }
                failedCount++;
                System.err.println("[DEBUG] sendOnce: failedCount=" + failedCount);
                // 如果连续失败次数过多（超过100次），则停止
                if (failedCount > 100) {
                    stopWithError(runGeneration, new RuntimeException(
                            "Too many consecutive failures: " + failedCount, error));
                }
            }
            return;
        }

        Listener listenerSnapshot;
        long count;
        synchronized (this) {
            if (!isCurrent(runGeneration, State.RUNNING)) {
                return;
            }
            // 发送成功，重置失败计数
            failedCount = 0L;
            count = ++sentCount;
            listenerSnapshot = listener;
            System.err.println("[DEBUG] sendOnce: sentCount=" + count);
        }
        listenerSnapshot.onMessageSent(count, text);
        System.err.println("[DEBUG] sendOnce: listener notified");
    }

    private void stopWithError(long runGeneration, Throwable error) {
        Listener listenerSnapshot;
        synchronized (this) {
            if (generation != runGeneration) {
                return;
            }
            generation++;
            if (scheduledTask != null) {
                scheduledTask.cancel(false);
                scheduledTask = null;
            }
            activePlan = null;
            source = null;
            state = State.STOPPED;
            listenerSnapshot = listener;
        }
        listenerSnapshot.onError(error);
        listenerSnapshot.onStateChanged(State.STOPPED);
    }

    private boolean isCurrent(long runGeneration, State requiredState) {
        return generation == runGeneration && state == requiredState;
    }

    @Override
    public void close() {
        stop();
        executor.shutdownNow();
    }
}
