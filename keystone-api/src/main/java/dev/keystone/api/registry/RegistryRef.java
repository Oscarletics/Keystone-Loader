package dev.keystone.api.registry;

import dev.keystone.api.Identifier;
import java.util.function.Supplier;

/**
 * A handle to registered content. The value is created lazily by the adapter during the
 * game's registration phase, so call {@link #get()} only after loading has finished.
 * @param <T> the content type
 */
public interface RegistryRef<T> extends Supplier<T> {
    /**
     * @return the registered id
     */
    Identifier id();
    /**
     * @return whether the value exists yet
     */
    boolean isBound();
}
