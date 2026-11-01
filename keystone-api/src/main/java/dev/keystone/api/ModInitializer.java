package dev.keystone.api;

/** Common (client and server) entrypoint, declared as {@code entrypoints.main} in the manifest. */
public interface ModInitializer {
    /**
     * Called once, during loading, before the game registries are frozen.
     * Register content and event listeners here.
     * @param ctx this mod's context
     */
    void init(ModContext ctx);
}
