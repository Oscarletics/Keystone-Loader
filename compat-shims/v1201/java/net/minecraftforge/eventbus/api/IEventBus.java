package net.minecraftforge.eventbus.api;

import java.util.function.Consumer;
/** Forge event bus (backed by Keystone's EventCore). post returns true when the event was canceled. */
public interface IEventBus {
    void register(Object target);
    void unregister(Object target);
    boolean post(Event event);
    <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Class<T> type, Consumer<T> listener);
    default <T extends Event> void addListener(Consumer<T> l) { addListener(EventPriority.NORMAL, false, (Class<T>) null, l); }
    default <T extends Event> void addListener(EventPriority p, Consumer<T> l) { addListener(p, false, (Class<T>) null, l); }
    default <T extends Event> void addListener(EventPriority p, boolean rc, Consumer<T> l) { addListener(p, rc, (Class<T>) null, l); }
    default <T extends Event> void addListener(EventPriority p, boolean rc, Class<T> type, Consumer<T> l, boolean unused) { addListener(p, rc, type, l); }
    default <T extends Event> void addListener(Class<T> type, Consumer<T> l) { addListener(EventPriority.NORMAL, false, type, l); }
    default <T extends Event> void addGenericListener(Class<?> generic, Consumer<T> l) { addListener(l); }
    default void start() {}
    default void shutdown() {}
    // Targets of Keystone's converter rewrite (the event class is read from the lambda at conversion time).
    @SuppressWarnings({"unchecked", "rawtypes"}) default void keystone$addListener(Consumer l, Class type) { addListener(EventPriority.NORMAL, false, type, l); }
    @SuppressWarnings({"unchecked", "rawtypes"}) default void keystone$addListener(EventPriority p, Consumer l, Class type) { addListener(p, false, type, l); }
    @SuppressWarnings({"unchecked", "rawtypes"}) default void keystone$addListener(EventPriority p, boolean rc, Consumer l, Class type) { addListener(p, rc, type, l); }
    @SuppressWarnings({"unchecked", "rawtypes"}) default void keystone$addListener(boolean rc, Consumer l, Class type) { addListener(EventPriority.NORMAL, rc, type, l); }
}
