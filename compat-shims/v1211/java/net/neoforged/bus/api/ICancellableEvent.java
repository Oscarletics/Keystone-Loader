package net.neoforged.bus.api;

/** An event listeners can cancel. */
public interface ICancellableEvent {
    default void setCanceled(boolean canceled) { ((Event) this).keystone$canceled = canceled; }
    default boolean isCanceled() { return ((Event) this).keystone$canceled; }
}
