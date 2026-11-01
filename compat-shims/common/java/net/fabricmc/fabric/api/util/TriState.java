package net.fabricmc.fabric.api.util;

import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Fabric API's three-valued boolean (fabric-api-base). */
public enum TriState {
    FALSE, DEFAULT, TRUE;

    public static TriState of(boolean b) { return b ? TRUE : FALSE; }
    public static TriState of(Boolean b) { return b == null ? DEFAULT : of(b.booleanValue()); }
    public boolean get() { return this == TRUE; }
    public Boolean getBoxed() { return this == DEFAULT ? null : get(); }
    public boolean orElse(boolean value) { return this == DEFAULT ? value : get(); }
    public boolean orElseGet(BooleanSupplier s) { return this == DEFAULT ? s.getAsBoolean() : get(); }
    public <T> Optional<T> map(BooleanFunction<? extends T> mapper) { return this == DEFAULT ? Optional.empty() : Optional.ofNullable(mapper.apply(get())); }
    public <X extends Throwable> boolean orElseThrow(Supplier<X> s) throws X { if (this == DEFAULT) throw s.get(); return get(); }

    /** A function from boolean. */
    @FunctionalInterface public interface BooleanFunction<R> { R apply(boolean value); }
}
