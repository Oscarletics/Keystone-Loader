package dev.keystone.api.config;

/** Live config values, reloaded when the file changes or {@link #reload()} is called. */
public interface ModConfig {
    /**
     * @param key key
     * @param <T> type
     * @return current value (the server's value while a synced config is applied on the client)
     */
    <T> T get(ConfigSpec.Key<T> key);
    /**
     * @param key key
     * @param value new value, saved to disk (and synced to clients if the spec requested it)
     * @param <T> type
     */
    <T> void set(ConfigSpec.Key<T> key, T value);
    /**
     * Re-reads the config file from disk, keeping defaults for missing or invalid values.
     * Synced configs are pushed to connected clients after a reload on the server.
     */
    default void reload() {}
    /**
     * @param listener called after a value changes, a reload, or a server sync
     */
    default void onChange(Runnable listener) {}
    /**
     * @return whether this side is currently showing server-authoritative values
     */
    default boolean syncedFromServer() { return false; }
}
