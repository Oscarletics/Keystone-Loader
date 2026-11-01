package dev.keystone.api.event;

/**
 * Event callback.
 * @param <E> event type
 */
@FunctionalInterface
public interface Listener<E extends Event> {
    /**
     * @param event the event
     */
    void handle(E event);
}
