package dev.keystone.api.event;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Reference, thread-safe {@link EventBus}. Adapters may use it directly; mods can use it for
 * their own internal events. A listener that throws is reported and skipped; the exception is not
 * propagated to the poster, and later listeners still run. {@link VirtualMachineError} (including
 * {@link OutOfMemoryError}) and {@link ThreadDeath} are not caught.
 */
public final class SimpleEventBus implements EventBus {
    /**
     * Receives a listener failure. Must not throw. The loader installs one that names the mod and
     * rate-limits repeats; {@code null} restores the built-in logger.
     */
    public interface FailureSink {
        /**
         * @param event event id, for the log
         * @param listener the listener that threw
         * @param error the throwable
         */
        void onFailure(String event, Listener<?> listener, Throwable error);
    }

    private static volatile FailureSink globalSink;
    private static final java.util.concurrent.ConcurrentHashMap<String, int[]> repeats = new java.util.concurrent.ConcurrentHashMap<String, int[]>();

    /**
     * @param sink handler, or null for the built-in logger
     */
    public static void setFailureSink(FailureSink sink) { globalSink = sink; }

    /** For tests: forgets the built-in rate limiter and the sink. */
    static void resetForTests() { repeats.clear(); globalSink = null; }
    private static final class Entry {
        final Priority priority; final boolean receiveCancelled; final Listener<Event> listener; final long order;
        Entry(Priority p, boolean rc, Listener<Event> l, long o) { priority = p; receiveCancelled = rc; listener = l; order = o; }
    }
    private static final Comparator<Entry> ORDER = new Comparator<Entry>() {
        @Override public int compare(Entry a, Entry b) {
            int c = a.priority.compareTo(b.priority);
            return c != 0 ? c : Long.compare(a.order, b.order);
        }
    };
    private final Map<EventKey<?>, List<Entry>> listeners = new ConcurrentHashMap<EventKey<?>, List<Entry>>();
    private long counter;

    @Override
    @SuppressWarnings("unchecked")
    public <E extends Event> Subscription on(EventKey<E> key, Priority priority, boolean receiveCancelled, Listener<? super E> listener) {
        final Entry e;
        synchronized (this) { e = new Entry(priority, receiveCancelled, (Listener<Event>) listener, counter++); }
        final List<Entry> list = listeners.computeIfAbsent(key, k -> new CopyOnWriteArrayList<Entry>());
        synchronized (list) {
            List<Entry> sorted = new ArrayList<Entry>(list);
            sorted.add(e);
            Collections.sort(sorted, ORDER);
            list.clear();
            list.addAll(sorted);
        }
        return () -> list.remove(e);
    }

    @Override
    public <E extends Event> E post(EventKey<E> key, E event) {
        List<Entry> list = listeners.get(key);
        if (list == null) return event;
        for (Entry e : list) {
            if (event instanceof Cancellable && ((Cancellable) event).isCancelled() && !e.receiveCancelled) continue;
            try {
                e.listener.handle(event);
            } catch (Throwable t) {
                rethrowIfFatal(t);
                report(key, e.listener, t);
            }
        }
        return event;
    }

    private static void report(EventKey<?> key, Listener<?> listener, Throwable t) {
        FailureSink sink = globalSink;
        try {
            if (sink != null) { sink.onFailure(String.valueOf(key), listener, t); return; }
        } catch (Throwable fromSink) {
            rethrowIfFatal(fromSink);
        }
        builtin(key, listener, t);
    }

    /** Same rule as the loader guard: these must reach the JVM, not the log. */
    @SuppressWarnings("removal")
    private static void rethrowIfFatal(Throwable error) {
        if (error instanceof ThreadDeath) throw (ThreadDeath) error;
        if (error instanceof VirtualMachineError) throw (VirtualMachineError) error;
    }

    private static void builtin(EventKey<?> key, Listener<?> listener, Throwable t) {
        String id = listener == null ? "unknown" : listener.getClass().getName();
        String top = "";
        StackTraceElement[] st = t.getStackTrace();
        if (st != null && st.length > 0) top = st[0].getClassName() + "." + st[0].getMethodName();
        String sig = id + "|" + t.getClass().getName() + "|" + top;
        int[] n = repeats.get(sig);
        if (n == null) {
            int[] created = new int[]{0};
            int[] prev = repeats.putIfAbsent(sig, created);
            n = prev == null ? created : prev;
        }
        int count;
        synchronized (n) { count = ++n[0]; }
        if (count != 1 && count != 10 && count != 100 && (count < 1000 || count % 1000 != 0)) return;
        System.err.println("[Keystone] Event listener " + id + " failed during " + key + " (" + count + "): " + t);
        if (count == 1) t.printStackTrace(System.err);
    }
}
