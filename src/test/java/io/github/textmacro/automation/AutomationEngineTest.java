package io.github.textmacro.automation;

import io.github.textmacro.model.SendMode;
import io.github.textmacro.model.SendPlan;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutomationEngineTest {
    @Test
    void preventsDuplicateRunsAndStopsFutureSends() throws Exception {
        CountDownLatch firstSend = new CountDownLatch(1);
        AtomicInteger calls = new AtomicInteger();
        MessageSender sender = (text, restoreClipboard) -> {
            calls.incrementAndGet();
            firstSend.countDown();
        };
        SendPlan plan = new SendPlan(SendMode.FIXED, "hello", List.of(), 500L, true);

        try (AutomationEngine engine = new AutomationEngine(sender)) {
            assertTrue(engine.start(plan, 0));
            assertFalse(engine.start(plan, 0));
            assertTrue(firstSend.await(2, TimeUnit.SECONDS));

            engine.stop();
            int callsAtStop = calls.get();
            Thread.sleep(650L);

            assertEquals(callsAtStop, calls.get());
            assertEquals(AutomationEngine.State.STOPPED, engine.state());
        }
    }

    @Test
    void supportsOneMillisecondFixedDelayWithoutQueuingDuplicateRuns() throws Exception {
        CountDownLatch sends = new CountDownLatch(10);
        MessageSender sender = (text, restoreClipboard) -> sends.countDown();
        SendPlan plan = new SendPlan(SendMode.FIXED, "fast", List.of(), 1L, false);

        try (AutomationEngine engine = new AutomationEngine(sender)) {
            assertTrue(engine.start(plan, 0));
            assertTrue(sends.await(5, TimeUnit.SECONDS));
            assertFalse(engine.start(plan, 0));
            engine.stop();
            assertEquals(AutomationEngine.State.STOPPED, engine.state());
        }
    }

    @Test
    void stopCancelsCountdown() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        MessageSender sender = (text, restoreClipboard) -> calls.incrementAndGet();
        SendPlan plan = new SendPlan(SendMode.FIXED, "hello", List.of(), 500L, true);

        try (AutomationEngine engine = new AutomationEngine(sender)) {
            engine.start(plan, 2);
            engine.stop();
            Thread.sleep(1_100L);

            assertEquals(0, calls.get());
            assertEquals(AutomationEngine.State.STOPPED, engine.state());
        }
    }
}
