package net.neoforged.neoforge.server.permission.nodes;

public final class PermissionType<T> {
    private final Class<T> type; private final String name;
    PermissionType(Class<T> type, String name) { this.type = type; this.name = name; }
    public Class<T> typeToken() { return type; }
    public String typeName() { return name; }
    @Override public boolean equals(Object o) { return o instanceof PermissionType<?> p && p.name.equals(name); }
    @Override public int hashCode() { return name.hashCode(); }
    @Override public String toString() { return name; }
}
