package dev.keystone.api.config;

import java.util.*;

/** Describes a mod's config file: typed keys with defaults and comments. */
public final class ConfigSpec {
    /**
     * One entry.
     * @param <T> value type
     */
    public static final class Key<T> {
        private final String path; private final T def; private final String comment; private final Class<T> type;
        private int min = Integer.MIN_VALUE, max = Integer.MAX_VALUE;
        Key(String p, Class<T> t, T d, String c) { path = p; type = t; def = d; comment = c; }
        /** @return lower bound for integer keys */ public int min() { return min; }
        /** @return upper bound for integer keys */ public int max() { return max; }
        /**
         * @return dotted path
         */ public String path() { return path; }
        /**
         * @return default
         */ public T defaultValue() { return def; }
        /**
         * @return comment
         */ public String comment() { return comment; }
        /**
         * @return type
         */ public Class<T> type() { return type; }
    }
    private final Map<String, Key<?>> keys = new LinkedHashMap<String, Key<?>>();
    private boolean syncToClients;
    /**
     * @param path dotted path
     * @param def default
     * @param comment comment
     * @return key
     */
    public Key<Boolean> bool(String path, boolean def, String comment) { return add(new Key<Boolean>(path, Boolean.class, def, comment)); }
    /**
     * @param path path
     * @param def default
     * @param min min
     * @param max max
     * @param comment comment
     * @return key
     */
    public Key<Integer> integer(String path, int def, int min, int max, String comment) {
        if (def < min || def > max) throw new IllegalArgumentException(path + ": default out of range");
        Key<Integer> k = new Key<Integer>(path, Integer.class, def, comment); k.min = min; k.max = max;
        return add(k);
    }
    /**
     * @param path path
     * @param def default
     * @param comment comment
     * @return key
     */
    public Key<String> string(String path, String def, String comment) { return add(new Key<String>(path, String.class, def, comment)); }
    /**
     * @return this, marking the config server-authoritative and synced to clients
     */
    public ConfigSpec syncToClients() { syncToClients = true; return this; }
    /**
     * @return whether synced
     */ public boolean isSynced() { return syncToClients; }
    /**
     * @return all keys in declaration order
     */ public Collection<Key<?>> keys() { return Collections.unmodifiableCollection(keys.values()); }
    private <T> Key<T> add(Key<T> k) {
        if (keys.containsKey(k.path)) throw new IllegalArgumentException("Duplicate config key " + k.path);
        keys.put(k.path, k); return k;
    }
}
