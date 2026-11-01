package dev.keystone.api.event;

import dev.keystone.api.Identifier;

/**
 * Typed key for an event. Keys are compared by id.
 * @param <E> the event type
 */
public final class EventKey<E extends Event> {
    private final Identifier id;
    private final Class<E> type;
    private EventKey(Identifier id, Class<E> type) { this.id = id; this.type = type; }
    /**
     * @param id unique id, also used by Python mods (e.g. {@code keystone:player/block_broken})
     * @param type event class
     * @param <E> event type
     * @return the key
     */
    public static <E extends Event> EventKey<E> of(Identifier id, Class<E> type) { return new EventKey<E>(id, type); }
    /**
     * @return the id
     */
    public Identifier id() { return id; }
    /**
     * @return the event class
     */
    public Class<E> type() { return type; }
    @Override public boolean equals(Object o) { return o instanceof EventKey && ((EventKey<?>) o).id.equals(id); }
    @Override public int hashCode() { return id.hashCode(); }
    @Override public String toString() { return "EventKey[" + id + "]"; }
}
