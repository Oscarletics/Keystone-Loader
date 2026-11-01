package dev.keystone.api.registry;

import dev.keystone.api.Identifier;
import java.util.Optional;

/**
 * A registry of game content. Registration takes a version-independent definition {@code D}
 * and yields a live object {@code T} built by the adapter.
 * @param <D> definition type (e.g. {@code BlockDefinition})
 * @param <T> live type (e.g. {@code Block})
 */
public interface Registry<D, T> {
    /**
     * @return this registry's id, e.g. {@code minecraft:block}
     */
    Identifier id();
    /**
     * Registers content in the calling mod's namespace.
     * @param path the path; the namespace is the calling mod's id
     * @param definition what to create
     * @return a handle to the content
     * @throws IllegalStateException if called after registration closed
     */
    RegistryRef<T> register(String path, D definition);
    /**
     * Looks up content, including vanilla and other mods' content.
     * @param id the id
     * @return the value, if present
     */
    Optional<T> get(Identifier id);
}
