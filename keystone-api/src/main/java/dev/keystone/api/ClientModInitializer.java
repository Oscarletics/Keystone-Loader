package dev.keystone.api;

/** Client-only entrypoint, declared as {@code entrypoints.client}. Never called on dedicated servers. */
public interface ClientModInitializer {
    /**
     * Called after {@link ModInitializer#init} on the physical client.
     * @param ctx this mod's context
     */
    void initClient(ModContext ctx);
}
