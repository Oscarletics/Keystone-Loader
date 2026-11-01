package net.fabricmc.fabric.api.event;

import net.minecraft.resources.ResourceLocation;

import java.lang.reflect.Array;
import java.util.*;
import java.util.function.Function;

/** Creates array-backed events (Keystone's implementation of Fabric's). */
public final class EventFactory {
    private EventFactory() {}

    public static boolean isProfilingEnabled() { return false; }
    public static void invalidate() {}

    public static <T> Event<T> createArrayBacked(Class<? super T> type, Function<T[], T> invokerFactory) {
        return new ArrayBacked<T>(type, invokerFactory, new ResourceLocation[]{Event.DEFAULT_PHASE});
    }

    public static <T> Event<T> createArrayBacked(Class<T> type, final T emptyInvoker, final Function<T[], T> invokerFactory) {
        return createArrayBacked(type, (T[] listeners) -> listeners.length == 0 ? emptyInvoker : listeners.length == 1 ? listeners[0] : invokerFactory.apply(listeners));
    }

    public static <T> Event<T> createWithPhases(Class<? super T> type, Function<T[], T> invokerFactory, ResourceLocation... defaultPhases) {
        return new ArrayBacked<T>(type, invokerFactory, defaultPhases);
    }

    /** Listeners per phase; default phases first in the given order, then others in first-use order. */
    static final class ArrayBacked<T> extends Event<T> {
        private final Class<? super T> type;
        private final Function<T[], T> factory;
        private final LinkedHashMap<ResourceLocation, List<T>> phases = new LinkedHashMap<ResourceLocation, List<T>>();

        ArrayBacked(Class<? super T> type, Function<T[], T> factory, ResourceLocation[] defaults) {
            this.type = type; this.factory = factory;
            for (ResourceLocation p : defaults) phases.put(p, new ArrayList<T>());
            phases.putIfAbsent(DEFAULT_PHASE, new ArrayList<T>());
            rebuild();
        }

        @Override public void register(T listener) { register(DEFAULT_PHASE, listener); }

        @Override public synchronized void register(ResourceLocation phase, T listener) {
            Objects.requireNonNull(listener, "listener");
            phases.computeIfAbsent(phase, p -> new ArrayList<T>()).add(listener);
            rebuild();
        }

        @Override public synchronized void addPhaseOrdering(ResourceLocation first, ResourceLocation second) {
            List<ResourceLocation> order = new ArrayList<ResourceLocation>(phases.keySet());
            if (!order.contains(first)) order.add(first);
            if (!order.contains(second)) order.add(second);
            if (order.indexOf(first) > order.indexOf(second)) { order.remove(first); order.add(order.indexOf(second), first); }
            LinkedHashMap<ResourceLocation, List<T>> n = new LinkedHashMap<ResourceLocation, List<T>>();
            for (ResourceLocation p : order) n.put(p, phases.containsKey(p) ? phases.get(p) : new ArrayList<T>());
            phases.clear(); phases.putAll(n);
            rebuild();
        }

        @SuppressWarnings("unchecked")
        private void rebuild() {
            List<T> all = new ArrayList<T>();
            for (List<T> l : phases.values()) all.addAll(l);
            T[] arr = (T[]) Array.newInstance(type, all.size());
            invoker = factory.apply(all.toArray(arr));
        }
    }
}
