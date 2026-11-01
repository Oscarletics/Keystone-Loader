package dev.keystone.api.event;

/** An event whose default action can be prevented. */
public interface Cancellable extends Event {
    /**
     * @return whether a listener cancelled it
     */
    boolean isCancelled();
    /**
     * @param cancelled new state
     */
    void setCancelled(boolean cancelled);
}
