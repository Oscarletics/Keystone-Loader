package dev.keystone.api.block;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * A small typed key-value store that adapters persist with a block entity, world, player or entity.
 * Prefer namespaced keys (for example {@code glowberries:harvests}) on world data, which is shared
 * by every mod in that dimension.
 */
public final class PersistentData {
    private final Map<String, Integer> ints = new LinkedHashMap<String, Integer>();
    private final Map<String, String> strings = new LinkedHashMap<String, String>();
    private final Map<String, Boolean> bools = new LinkedHashMap<String, Boolean>();
    private Runnable onChange;

    /**
     * Called after a mutating operation. Used by the adapter to mark the store dirty.
     * @param listener listener, or {@code null} to clear
     */
    public void setOnChange(Runnable listener) { onChange = listener; }

    private void changed() { if (onChange != null) onChange.run(); }

    /** @param key key @param value value */ public void putInt(String key, int value) { ints.put(key, value); changed(); }
    /** @param key key @param def default @return value */ public int getInt(String key, int def) {
        Integer v = ints.get(key); return v == null ? def : v;
    }
    /** @param key key @param value value */ public void putString(String key, String value) { strings.put(key, value); changed(); }
    /** @param key key @param def default @return value */ public String getString(String key, String def) {
        String v = strings.get(key); return v == null ? def : v;
    }
    /** @param key key @param value value */ public void putBoolean(String key, boolean value) { bools.put(key, value); changed(); }
    /** @param key key @param def default @return value */ public boolean getBoolean(String key, boolean def) {
        Boolean v = bools.get(key); return v == null ? def : v;
    }
    /** @param key key @return whether a value is stored */ public boolean contains(String key) {
        return ints.containsKey(key) || strings.containsKey(key) || bools.containsKey(key);
    }
    /** Removes a key of any type. @param key key */ public void remove(String key) {
        boolean c = ints.remove(key) != null | strings.remove(key) != null | bools.remove(key) != null;
        if (c) changed();
    }
    /** Clears every key. */ public void clear() {
        if (ints.isEmpty() && strings.isEmpty() && bools.isEmpty()) return;
        ints.clear(); strings.clear(); bools.clear(); changed();
    }
    /**
     * Replaces this store with {@code other}'s values and notifies listeners once.
     * @param other source
     */
    public void replaceFrom(PersistentData other) {
        ints.clear(); strings.clear(); bools.clear();
        ints.putAll(other.ints); strings.putAll(other.strings); bools.putAll(other.bools);
        changed();
    }
    /** @return integer keys */ public Set<String> intKeys() { return Collections.unmodifiableSet(ints.keySet()); }
    /** @return string keys */ public Set<String> stringKeys() { return Collections.unmodifiableSet(strings.keySet()); }
    /** @return boolean keys */ public Set<String> booleanKeys() { return Collections.unmodifiableSet(bools.keySet()); }
    /** @return whether any value is stored */ public boolean isEmpty() {
        return ints.isEmpty() && strings.isEmpty() && bools.isEmpty();
    }
}
