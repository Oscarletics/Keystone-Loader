package dev.keystone.api.event;

/** Returned by {@link EventBus#on}; call {@link #unsubscribe()} to remove the listener. */
public interface Subscription {
    /** Removes the listener. Idempotent. */
    void unsubscribe();
}
