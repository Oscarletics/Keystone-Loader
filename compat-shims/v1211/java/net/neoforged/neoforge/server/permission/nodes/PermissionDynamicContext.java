package net.neoforged.neoforge.server.permission.nodes;

import java.util.Objects;

public final class PermissionDynamicContext<T> {
    private final PermissionDynamicContextKey<T> key; private final T value;
    PermissionDynamicContext(PermissionDynamicContextKey<T> key, T value) { this.key = key; this.value = value; }
    public PermissionDynamicContextKey<T> getDynamic() { return key; }
    public T getValue() { return value; }
    public String getSerializedValue() { return key.serializer().apply(value); }
    @Override public boolean equals(Object o) { return o instanceof PermissionDynamicContext<?> c && c.key.equals(key) && Objects.equals(c.value, value); }
    @Override public int hashCode() { return Objects.hash(key, value); }
}
