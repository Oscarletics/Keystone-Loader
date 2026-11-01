package dev.keystone.api.config;

/** Live config values, reloaded when the file changes. */
public interface ModConfig {
    /**
     * @param key key
     * @param <T> type
     * @return current value
     */
    <T> T get(ConfigSpec.Key<T> key);
    /**
     * @param key key
     * @param value new value, saved to disk
     * @param <T> type
     */
    <T> void set(ConfigSpec.Key<T> key, T value);
}
