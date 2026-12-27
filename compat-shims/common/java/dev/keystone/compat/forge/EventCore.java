package dev.keystone.compat.forge;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * The event bus behind the Forge and NeoForge {@code IEventBus} shims: listeners by event class, five priorities,
 * cancellation, and {@code @SubscribeEvent} scanning (matched by annotation name, so it serves both loaders).
 */
public final class EventCore {
    /** Implemented by both loaders' event base classes. */
    public interface Cancel { boolean keystone$isCanceled(); }

    private static final class L {
        final Class<?> type; final int priority; final boolean receiveCanceled; final Consumer<Object> fn; final Object owner;
        L(Class<?> type, int priority, boolean rc, Consumer<Object> fn, Object owner) { this.type = type; this.priority = priority; this.receiveCanceled = rc; this.fn = fn; this.owner = owner; }
    }

    private final List<L> listeners = new CopyOnWriteArrayList<>();
    private final String name;

    /** @param name for error messages */
    public EventCore(String name) { this.name = name; }

    /** @param priority 0 (highest) to 4 (lowest) */
    @SuppressWarnings("unchecked")
    public synchronized void add(int priority, boolean receiveCanceled, Class<?> type, Consumer<?> fn, Object owner) {
        if (type == null) {
            // a lambda/method reference: its event type is learned from which events it accepts (see post)
            Consumer<Object> raw = (Consumer<Object>) fn;
            java.util.Map<Class<?>, Boolean> seen = new java.util.concurrent.ConcurrentHashMap<>();
            fn = (Consumer<Object>) e -> {
                Boolean ok = seen.get(e.getClass());
                if (ok == Boolean.FALSE) return;
                try { raw.accept(e); if (ok == null) seen.put(e.getClass(), true); }
                catch (ClassCastException x) {
                    StackTraceElement[] st = x.getStackTrace();
                    if (ok == null && st.length > 0 && (st[0].getClassName().contains("$$Lambda") || st[0].getClassName().startsWith(EventCore.class.getName()))) seen.put(e.getClass(), false);
                    else throw x;
                }
            };
            type = Object.class;
        }
        List<L> n = new ArrayList<>(listeners);
        n.add(new L(type, priority, receiveCanceled, (Consumer<Object>) fn, owner));
        n.sort(Comparator.comparingInt(l -> l.priority)); // stable: registration order within a priority
        listeners.clear(); listeners.addAll(n);
    }

    /** Registers the {@code @SubscribeEvent} methods: static ones for a Class, instance ones for an object. */
    public void register(Object target) {
        if (register(target, t -> true) == 0) dev.keystone.loader.KeystoneLoader.log("Compat: " + (target instanceof Class<?> k ? k : target.getClass()).getName() + " was registered on " + name + " but has no @SubscribeEvent methods");
    }

    /** Registers only the {@code @SubscribeEvent} methods whose event type {@code accept} admits; returns how many. */
    public int register(Object target, java.util.function.Predicate<Class<?>> accept) {
        boolean statics = target instanceof Class;
        Class<?> c = statics ? (Class<?>) target : target.getClass();
        int found = 0;
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
            for (Method m : k.getDeclaredMethods()) {
                Annotation sub = null;
                for (Annotation a : m.getDeclaredAnnotations()) if (a.annotationType().getSimpleName().equals("SubscribeEvent")) sub = a;
                if (sub == null || Modifier.isStatic(m.getModifiers()) != statics || m.getParameterCount() != 1 || !accept.test(m.getParameterTypes()[0])) continue;
                int prio = 2; boolean rc = false;
                try { prio = ((Enum<?>) sub.annotationType().getMethod("priority").invoke(sub)).ordinal(); } catch (Exception ignored) {}
                try { rc = (Boolean) sub.annotationType().getMethod("receiveCanceled").invoke(sub); } catch (Exception ignored) {}
                m.setAccessible(true);
                final Object inst = statics ? null : target;
                add(prio, rc, m.getParameterTypes()[0], e -> {
                    try { m.invoke(inst, e); }
                    catch (java.lang.reflect.InvocationTargetException x) { throw sneaky(x.getCause()); }
                    catch (IllegalAccessException x) { throw new IllegalStateException(x); }
                }, target);
                found++;
            }
            if (statics) break;
        }
        return found;
    }

    public void unregister(Object target) { listeners.removeIf(l -> l.owner == target); }

    /** @return the event, after every matching listener ran (canceled events skip listeners that don't receive them) */
    public <T> T post(T event) {
        for (L l : listeners) {
            if (!l.type.isInstance(event)) continue;
            if (!l.receiveCanceled && event instanceof Cancel && ((Cancel) event).keystone$isCanceled()) continue;
            try {
                l.fn.accept(event);
            } catch (Throwable t) {
                dev.keystone.loader.failure.HandlerGuard.rethrowIfFatal(t);
                dev.keystone.loader.failure.HandlerGuard.onFailure(name + " " + event.getClass().getSimpleName(), l.owner, t);
            }
        }
        return event;
    }

    /** @return true if anything listens for this type (lets hooks skip building events) */
    public boolean has(Class<?> type) { for (L l : listeners) if (l.type.isAssignableFrom(type) || type.isAssignableFrom(l.type)) return true; return false; }

    @SuppressWarnings("unchecked")
    private static <X extends Throwable> RuntimeException sneaky(Throwable t) throws X { throw (X) t; }
}
