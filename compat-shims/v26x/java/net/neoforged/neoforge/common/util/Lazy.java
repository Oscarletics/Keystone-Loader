package net.neoforged.neoforge.common.util;

import java.util.function.Supplier;

/** A supplier computed once on first use (until invalidated). */
public final class Lazy<T> implements Supplier<T> {
    private final Supplier<T> factory;
    private volatile boolean done;
    private T value;
    private Lazy(Supplier<T> factory) { this.factory = factory; }
    public static <T> Lazy<T> of(Supplier<T> factory) { return new Lazy<>(factory); }
    public synchronized void invalidate() { done = false; value = null; }
    @Override public T get() {
        if (!done) synchronized (this) { if (!done) { value = factory.get(); done = true; } }
        return value;
    }
}
