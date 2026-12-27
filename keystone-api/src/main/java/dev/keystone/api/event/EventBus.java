package dev.keystone.api.event;

/** Publish/subscribe bus for game and mod events. */
public interface EventBus {
    /**
     * @param key event key
     * @param priority order
     * @param receiveCancelled whether to receive events already cancelled
     * @param listener callback
     * @param <E> event type
     * @return subscription handle
     */
    <E extends Event> Subscription on(EventKey<E> key, Priority priority, boolean receiveCancelled, Listener<? super E> listener);
    /**
     * Subscribes at {@link Priority#NORMAL}, skipping cancelled events.
     * @param key event key
     * @param listener callback
     * @param <E> event type
     * @return subscription handle
     */
    default <E extends Event> Subscription on(EventKey<E> key, Listener<? super E> listener) { return on(key, Priority.NORMAL, false, listener); }
    /**
     * Delivers an event to all listeners in priority order. A listener that throws is reported and
     * skipped: the exception is not propagated to the caller, and later listeners still run.
     * {@code VirtualMachineError} and {@code ThreadDeath} are not caught.
     * @param key event key
     * @param event the event
     * @param <E> event type
     * @return the same event, for reading results such as cancellation
     */
    <E extends Event> E post(EventKey<E> key, E event);
}
