package dev.keystone.api.block;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** An integer block state property, e.g. {@code charges} 0-4. */
public final class IntProperty implements StateProperty<Integer> {
    private final String name;
    private final int min, max;
    private final List<Integer> values;
    private IntProperty(String name, int min, int max) {
        this.name = name; this.min = min; this.max = max;
        List<Integer> v = new ArrayList<Integer>(max - min + 1);
        for (int i = min; i <= max; i++) v.add(i);
        values = Collections.unmodifiableList(v);
    }
    /**
     * @param name lowercase name
     * @param min inclusive minimum
     * @param max inclusive maximum
     * @return the property
     */
    public static IntProperty of(String name, int min, int max) {
        if (name == null || name.isEmpty() || !name.equals(name.toLowerCase()))
            throw new IllegalArgumentException("property name must be lowercase: " + name);
        if (min > max) throw new IllegalArgumentException("min > max");
        if (max - min > 32) throw new IllegalArgumentException("int properties are limited to 33 values");
        return new IntProperty(name, min, max);
    }
    @Override public String name() { return name; }
    /** @return inclusive minimum */ public int min() { return min; }
    /** @return inclusive maximum */ public int max() { return max; }
    @Override public List<Integer> values() { return values; }
    @Override public boolean equals(Object o) { return o instanceof IntProperty && ((IntProperty) o).name.equals(name); }
    @Override public int hashCode() { return name.hashCode(); }
    @Override public String toString() { return "IntProperty[" + name + " " + min + ".." + max + "]"; }
}
