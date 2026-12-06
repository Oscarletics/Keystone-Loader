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
        PYTHON,
        /** Block entities and custom block state properties. */
        BLOCK_ENTITIES,
        /** Menu/container and screen API. Experimental: layout helpers may change. */
        GUI_MENUS,
        /** HUD overlay callbacks. */
        HUD,
        /** Tool and armour item definitions. */
        EQUIPMENT,
        /** Registered sounds and playback. */
        SOUNDS,
        /** Particle spawn. Custom particle types are experimental. */
        PARTICLES,
        /** Custom mob effects. Experimental. */
        MOB_EFFECTS,
        /**
         * Client key-input events. Experimental: 26.1–26.2 use GLFW, 26.3 uses SDL,
         * so key names are best-effort.
         */
        KEY_INPUT,
        /** Custom entity types, spawn eggs and simple AI. */
        ENTITIES,
        /** Persistent per-world, per-player and per-entity data. */
        SAVED_DATA,
        /** In-game config screen for registered mod configs. */
        CONFIG_SCREEN,
        /** Server-authoritative config values synced to clients. */
        CONFIG_SYNC,
        /** recipes, tags, loot tables and advancements registered from code */
        DATA_GENERATION,
        /** ores, patches, raw features and biome modifications */
        WORLDGEN,
        /** custom enchantments with behaviour hooks */
        ENCHANTMENTS,
        /** block entity renderers, entity render hooks, item properties and tints, block tints and layers */
        RENDERING,
        /** mod detection and the inter-mod API */
        INTER_MOD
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
