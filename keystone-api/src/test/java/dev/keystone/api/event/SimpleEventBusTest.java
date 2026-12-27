package dev.keystone.api.event;

import dev.keystone.api.Identifier;
import org.junit.jupiter.api.Test;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class SimpleEventBusTest {
    static final class Ping implements Cancellable {
        boolean cancelled;
        public boolean isCancelled() { return cancelled; }
        public void setCancelled(boolean c) { cancelled = c; }
    }
    static final EventKey<Ping> PING = EventKey.of(Identifier.of("test", "ping"), Ping.class);

    @Test void priorityOrderAndCancel() {
        SimpleEventBus bus = new SimpleEventBus();
        List<String> log = new ArrayList<>();
        bus.on(PING, Priority.LOW, false, e -> log.add("low"));
        bus.on(PING, Priority.LOW, true, e -> log.add("low-rc"));
        bus.on(PING, Priority.HIGHEST, false, e -> { log.add("highest"); e.setCancelled(true); });
        bus.on(PING, e -> log.add("normal"));
        assertTrue(bus.post(PING, new Ping()).isCancelled());
        assertEquals(List.of("highest", "low-rc"), log);
    }
    @Test void unsubscribe() {
        SimpleEventBus bus = new SimpleEventBus();
        int[] n = {0};
        Subscription s = bus.on(PING, e -> n[0]++);
        bus.post(PING, new Ping());
        s.unsubscribe();
        bus.post(PING, new Ping());
        assertEquals(1, n[0]);
    }

    @Test void listenerExceptionDoesNotStopOthers() {
        SimpleEventBus bus = new SimpleEventBus();
        List<String> log = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        SimpleEventBus.setFailureSink((event, listener, error) -> errors.add(event + " " + error.getMessage()));
        try {
            bus.on(PING, e -> { throw new IllegalStateException("bad-listener"); });
            bus.on(PING, e -> log.add("ok"));
            assertNotNull(bus.post(PING, new Ping()));
            assertEquals(List.of("ok"), log);
            assertEquals(1, errors.size());
            assertTrue(errors.get(0).contains("bad-listener"), errors.toString());
            assertTrue(errors.get(0).contains("test:ping"), errors.toString());
        } finally {
            SimpleEventBus.setFailureSink(null);
        }
    }

    @Test void virtualMachineErrorPropagates() {
        SimpleEventBus bus = new SimpleEventBus();
        int[] ran = {0};
        bus.on(PING, e -> { throw new TestVmError(); });
        bus.on(PING, e -> ran[0]++);
        assertThrows(TestVmError.class, () -> bus.post(PING, new Ping()));
        assertEquals(0, ran[0]);
    }

    @Test void threadDeathPropagates() {
        SimpleEventBus bus = new SimpleEventBus();
        int[] ran = {0};
        bus.on(PING, e -> { throw new ThreadDeath(); });
        bus.on(PING, e -> ran[0]++);
        assertThrows(ThreadDeath.class, () -> bus.post(PING, new Ping()));
        assertEquals(0, ran[0]);
    }

    @Test void fatalErrorFromTheSinkPropagates() {
        SimpleEventBus.setFailureSink((event, listener, error) -> { throw new OutOfMemoryError("from-sink"); });
        try {
            SimpleEventBus bus = new SimpleEventBus();
            bus.on(PING, e -> { throw new IllegalStateException("ordinary"); });
            assertThrows(OutOfMemoryError.class, () -> bus.post(PING, new Ping()));
        } finally {
            SimpleEventBus.setFailureSink(null);
        }
    }

    @Test void changingMessageDoesNotFloodTheBuiltinLog() {
        SimpleEventBus.resetForTests();
        SimpleEventBus bus = new SimpleEventBus();
        PrintStream old = System.err;
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        System.setErr(new PrintStream(buf, true, StandardCharsets.UTF_8));
        try {
            bus.on(PING, e -> { throw new IllegalStateException("n-" + System.nanoTime()); });
            for (int i = 0; i < 12; i++) bus.post(PING, new Ping());
        } finally {
            System.setErr(old);
            SimpleEventBus.resetForTests();
        }
        String log = buf.toString(StandardCharsets.UTF_8);
        int n = 0, at = 0;
        while ((at = log.indexOf("Event listener", at)) >= 0) { n++; at += "Event listener".length(); }
        assertEquals(2, n, log);
    }

    static final class TestVmError extends VirtualMachineError {
        private static final long serialVersionUID = 1L;
        TestVmError() { super("stop"); }
    }
}
