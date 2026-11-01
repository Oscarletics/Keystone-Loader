package dev.keystone.api;

/**
 * Optional capabilities that depend on the game version. Mods should check these rather than
 * the game version itself.
 */
public interface Features {
    /** Well-known feature keys. Adapters may expose more. */
    enum Feature {
        /** Item data components (1.20.5+); older versions emulate them on NBT. */
        ITEM_COMPONENTS,
        /** Flattened block ids and block states (1.13+). */
        FLATTENED_BLOCKS,
        /** Data-driven worldgen via data packs (1.18+ in full). */
        DATA_DRIVEN_WORLDGEN,
        /** Core-profile shader rendering (1.17+). */
        CORE_SHADERS,
        /** Python mods (needs a Java 17+ game runtime). */
        PYTHON
    }
    /**
     * @param feature the feature to test
     * @return whether the running adapter supports it natively or by emulation
     */
    boolean has(Feature feature);
    /**
     * @return the running game version, e.g. {@code 1.21.1}; for diagnostics only
     */
    String gameVersion();
    /**
     * @return the API version implemented by the running adapter
     */
    String apiVersion();
}
