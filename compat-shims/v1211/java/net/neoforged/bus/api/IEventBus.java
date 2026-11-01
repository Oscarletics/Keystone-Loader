package net.neoforged.bus.api;

import java.util.function.Consumer;
/** NeoForge event bus (backed by Keystone's EventCore). */
public interface IEventBus {
    void register(Object target);
    void unregister(Object target);
    <T extends Event> T post(T event);
    <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Class<T> type, Consumer<T> listener);
    default <T extends Event> void addListener(Class<T> type, Consumer<T> l) { addListener(EventPriority.NORMAL, false, type, l); }
    default <T extends Event> void addListener(EventPriority p, Class<T> type, Consumer<T> l) { addListener(p, false, type, l); }
    default <T extends Event> void addListener(boolean rc, Class<T> type, Consumer<T> l) { addListener(EventPriority.NORMAL, rc, type, l); }
    default <T extends Event> void addListener(Consumer<T> l) { addListener(EventPriority.NORMAL, false, (Class<T>) null, l); }
    default <T extends Event> void addListener(EventPriority p, Consumer<T> l) { addListener(p, false, (Class<T>) null, l); }
    default <T extends Event> void addListener(EventPriority p, boolean rc, Consumer<T> l) { addListener(p, rc, (Class<T>) null, l); }
    default <T extends Event> void addListener(boolean rc, Consumer<T> l) { addListener(EventPriority.NORMAL, rc, (Class<T>) null, l); }
    default void start() {}
    // Targets of Keystone's converter rewrite (the event class is read from the lambda at conversion time).
    @SuppressWarnings({"unchecked", "rawtypes"}) default void keystone$addListener(Consumer l, Class type) { addListener(EventPriority.NORMAL, false, type, l); }
    @SuppressWarnings({"unchecked", "rawtypes"}) default void keystone$addListener(EventPriority p, Consumer l, Class type) { addListener(p, false, type, l); }
    @SuppressWarnings({"unchecked", "rawtypes"}) default void keystone$addListener(EventPriority p, boolean rc, Consumer l, Class type) { addListener(p, rc, type, l); }
    @SuppressWarnings({"unchecked", "rawtypes"}) default void keystone$addListener(boolean rc, Consumer l, Class type) { addListener(EventPriority.NORMAL, rc, type, l); }
    // the event class was given explicitly: the rewrite's inferred type is ignored
    @SuppressWarnings({"unchecked", "rawtypes"}) default void keystone$addListener(Class type, Consumer l, Class inferred) { addListener(EventPriority.NORMAL, false, type, l); }
    @SuppressWarnings({"unchecked", "rawtypes"}) default void keystone$addListener(EventPriority p, Class type, Consumer l, Class inferred) { addListener(p, false, type, l); }
    @SuppressWarnings({"unchecked", "rawtypes"}) default void keystone$addListener(EventPriority p, boolean rc, Class type, Consumer l, Class inferred) { addListener(p, rc, type, l); }
}
