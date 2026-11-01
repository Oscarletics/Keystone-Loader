package net.neoforged.bus.api;

/** Base of every event. */
public abstract class Event implements dev.keystone.compat.forge.EventCore.Cancel {
    boolean keystone$canceled;
    protected Event() {}
    @Override public boolean keystone$isCanceled() { return keystone$canceled; }
}
