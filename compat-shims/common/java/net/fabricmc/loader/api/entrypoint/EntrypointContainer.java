package net.fabricmc.loader.api.entrypoint;

import net.fabricmc.loader.api.ModContainer;

/** An entrypoint instance and the mod providing it. */
public interface EntrypointContainer<T> {
    T getEntrypoint();
    ModContainer getProvider();
    default String getDefinition() { return ""; }
}
