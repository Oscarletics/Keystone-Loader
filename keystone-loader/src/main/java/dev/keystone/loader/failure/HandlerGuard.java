package dev.keystone.loader.failure;

import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.crash.ModAttribution;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Logs a mod event or callback failure with the mod id, then suppresses repeats so a ticking handler
 * cannot flood the log. Repeats are grouped by mod id, handler, exception class and top stack frame,
 * not by the exception message. Does not throw, except {@link ThreadDeath} and {@link VirtualMachineError}
 * (for example {@link OutOfMemoryError}), which propagate.
 * <p>
 * {@link LinkageError} (for example {@link NoSuchMethodError} or {@link NoClassDefFoundError}) is
 * isolated like any other handler failure. Inside one mod's handler it almost always means that mod
 * was built against a different Minecraft or library version, or an optional dependency is missing;
 * stopping the game would punish every other mod for it. The log names the mod, so the player can
 * remove or update it. At most {@link #MAX_BUCKETS} distinct failures are tracked; past that, the
 * buckets that logged least recently are dropped, so the map cannot grow without bound.
 */
public final class HandlerGuard {
    private static final class Bucket { int count; long lastLog; }
    private static final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<String, Bucket>();
    /** How long to wait before repeating a one-line reminder. */
    private static final long REPEAT_MS = 30000L;
    /** Upper bound on tracked distinct failures. */
    public static final int MAX_BUCKETS = 1024;
    /** After the cap is hit, evict down to this many so eviction does not run on every new failure. */
    static final int EVICT_TO = 768;
    private static final Object EVICT_LOCK = new Object();

    /** For tests: number of distinct failures currently tracked. */
    public static int trackedForTests() { return buckets.size(); }

    private HandlerGuard() {}

    /** For tests: forgets rate-limit counters. */
    public static void resetForTests() { buckets.clear(); }

    /**
     * Rethrows errors the JVM uses to stop a thread or the process. Handlers must not swallow these.
     * @param error a throwable from a mod, or null
     */
    @SuppressWarnings("removal")
    public static void rethrowIfFatal(Throwable error) {
        if (error instanceof ThreadDeath) throw (ThreadDeath) error;
        if (error instanceof VirtualMachineError) throw (VirtualMachineError) error;
    }

    /**
     * @param where what was running, for the log (event id, bus name)
     * @param owner the listener, or its class
     * @param error what the handler threw
     */
    public static void onFailure(String where, Object owner, Throwable error) {
        if (error == null) return;
        rethrowIfFatal(error);
        try {
            ModAttribution.Hit hit = ModAttribution.of(error);
            if (hit == null && owner != null) {
                Class<?> c = owner instanceof Class ? (Class<?>) owner : owner.getClass();
                hit = ModAttribution.ofClassName(c.getName());
            }
            String id = hit == null ? "unknown" : hit.modId;
            String label = hit == null ? listenerLabel(owner) : hit.describe();
            String top = top(error);
            // Message is deliberately not part of the key: a tick count or player name would defeat the limit.
            String sig = id + "\0" + where + "\0" + error.getClass().getName() + "\0" + top;
            Bucket b = buckets.get(sig);
            if (b == null) {
                Bucket created = new Bucket();
                Bucket prev = buckets.putIfAbsent(sig, created);
                b = prev == null ? created : prev;
                if (prev == null && buckets.size() > MAX_BUCKETS) evict();
            }
            int n;
            synchronized (b) {
                n = ++b.count;
                long now = System.currentTimeMillis();
                boolean first = n == 1;
                boolean milestone = n == 10 || n == 100 || n == 1000 || (n > 1000 && n % 1000 == 0);
                boolean due = !first && now - b.lastLog >= REPEAT_MS;
                if (!first && !milestone && !due) return;
                b.lastLog = now;
            }
            if (n == 1) {
                KeystoneLoader.logError("Event handler from " + label + " failed during " + where + " and was skipped: " + brief(error));
                KeystoneLoader.logError(stack(error));
            } else {
                KeystoneLoader.logError("Event handler from " + label + " failed again during " + where + " (" + n + " times, further repeats suppressed): " + brief(error));
            }
        } catch (Throwable secondary) {
            rethrowIfFatal(secondary);
            try { KeystoneLoader.logError("A mod event handler failed: " + error); }
            catch (Throwable nested) { rethrowIfFatal(nested); }
        }
    }

    /** Drops the buckets whose last log is oldest until {@link #EVICT_TO} remain. */
    private static void evict() {
        synchronized (EVICT_LOCK) {
            int over = buckets.size() - EVICT_TO;
            if (over <= 0) return;
            List<Map.Entry<String, Bucket>> all = new ArrayList<Map.Entry<String, Bucket>>(buckets.entrySet());
            all.sort((x, y) -> {
                long a, b;
                synchronized (x.getValue()) { a = x.getValue().lastLog; }
                synchronized (y.getValue()) { b = y.getValue().lastLog; }
                return Long.compare(a, b);
            });
            for (int i = 0; i < over && i < all.size(); i++) buckets.remove(all.get(i).getKey(), all.get(i).getValue());
        }
    }

    private static String listenerLabel(Object owner) {
        if (owner == null) return "an unknown mod";
        Class<?> c = owner instanceof Class ? (Class<?>) owner : owner.getClass();
        return "an unknown mod (" + c.getName() + ")";
    }

    private static String brief(Throwable t) {
        String m = t.getMessage();
        String n = t.getClass().getSimpleName();
        return m == null || m.isEmpty() ? n : n + ": " + m;
    }

    private static String top(Throwable t) {
        StackTraceElement[] st = t.getStackTrace();
        if (st == null || st.length == 0) return "";
        return st[0].getClassName() + "." + st[0].getMethodName();
    }

    private static String stack(Throwable t) {
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        return sw.toString();
    }
}
