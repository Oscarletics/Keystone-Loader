package dev.keystone.loader.compat;

/**
 * Implemented by a version adapter's compatibility layer (found with {@link java.util.ServiceLoader} on the game class
 * loader) to start converted mods of one loader type.
 */
public interface CompatRuntime {
    /** @return "fabric", "forge" or "neoforge" */
    String loader();

    /**
     * Runs a mod's entrypoints for a phase.
     * @param mod the converted mod
     * @param phase "main" (with Keystone's own mod init, before registries freeze), "client" (game client ready)
     *              or "server" (dedicated server only)
     * @throws Throwable anything the mod throws
     */
    void init(ConvertedMod mod, String phase) throws Throwable;

    /** Called once after every mod of this loader ran a phase. @param phase the phase */
    default void afterPhase(String phase) {}
}
