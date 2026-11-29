package dev.keystone.api.block;

import java.util.Arrays;
import java.util.List;
/** A boolean block state property, e.g. {@code lit}. */
public final class BooleanProperty implements StateProperty<Boolean> {
    private final String name;
    private BooleanProperty(String name) { this.name = name; }
    /**
     * @param name lowercase name, e.g. {@code lit}
     * @return the property
     */
    public static BooleanProperty of(String name) {
        if (name == null || name.isEmpty() || !name.equals(name.toLowerCase()))
            throw new IllegalArgumentException("property name must be lowercase: " + name);
        return new BooleanProperty(name);
    }
    @Override public String name() { return name; }
    @Override public List<Boolean> values() { return Arrays.asList(Boolean.FALSE, Boolean.TRUE); }
    @Override public boolean equals(Object o) { return o instanceof BooleanProperty && ((BooleanProperty) o).name.equals(name); }
    @Override public int hashCode() { return name.hashCode(); }
    @Override public String toString() { return "BooleanProperty[" + name + "]"; }
}
