package dev.keystone.api.event;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Reference, thread-safe {@link EventBus}. Adapters may use it directly; mods can use it for
 * their own internal events. Listener exceptions propagate to the poster.
 */
public final class SimpleEventBus implements EventBus {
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
            e.listener.handle(event);
        }
        return event;
    }
}
