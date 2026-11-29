package dev.keystone.api.block;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * A small typed key-value store for block entities. Values are written through to the
 * world's save data by the adapter.
 */
public final class PersistentData {
    private final Map<String, Integer> ints = new LinkedHashMap<String, Integer>();
    private final Map<String, String> strings = new LinkedHashMap<String, String>();
    private final Map<String, Boolean> bools = new LinkedHashMap<String, Boolean>();

    /** @param key key @param value value */ public void putInt(String key, int value) { ints.put(key, value); }
    /** @param key key @param def default @return value */ public int getInt(String key, int def) {
        Integer v = ints.get(key); return v == null ? def : v;
    }
    /** @param key key @param value value */ public void putString(String key, String value) { strings.put(key, value); }
    /** @param key key @param def default @return value */ public String getString(String key, String def) {
        String v = strings.get(key); return v == null ? def : v;
    }
    /** @param key key @param value value */ public void putBoolean(String key, boolean value) { bools.put(key, value); }
    /** @param key key @param def default @return value */ public boolean getBoolean(String key, boolean def) {
        Boolean v = bools.get(key); return v == null ? def : v;
    }
    /** @param key key @return whether a value is stored */ public boolean contains(String key) {
        return ints.containsKey(key) || strings.containsKey(key) || bools.containsKey(key);
    }
    /** @return integer keys */ public Set<String> intKeys() { return Collections.unmodifiableSet(ints.keySet()); }
    /** @return string keys */ public Set<String> stringKeys() { return Collections.unmodifiableSet(strings.keySet()); }
    /** @return boolean keys */ public Set<String> booleanKeys() { return Collections.unmodifiableSet(bools.keySet()); }
}
