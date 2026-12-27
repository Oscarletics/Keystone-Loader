package dev.keystone.api.event;

import dev.keystone.api.Identifier;
import org.junit.jupiter.api.Test;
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

    static final class TestVmError extends VirtualMachineError {
        private static final long serialVersionUID = 1L;
        TestVmError() { super("stop"); }
    }
}
