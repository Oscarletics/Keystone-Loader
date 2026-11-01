package dev.keystone.api.spi;

import dev.keystone.api.block.Block;
import dev.keystone.api.block.BlockDefinition;
import dev.keystone.api.item.Item;
import dev.keystone.api.item.ItemDefinition;
import dev.keystone.api.item.ItemStack;
import dev.keystone.api.registry.Registry;
import java.util.Iterator;
import java.util.ServiceLoader;

/**
 * Service-provider interface implemented by each version adapter. Mods do not call this
 * directly; static helpers such as {@code Registries} delegate to it.
 */
public interface KeystoneRuntime {
    /**
     * @return the block registry
     */
    Registry<BlockDefinition, Block> blocks();
    /**
     * @return the item registry
     */
    Registry<ItemDefinition, Item> items();
    /**
     * @param item the item
     * @param count stack size
     * @return a new stack
     */
    ItemStack createStack(Item item, int count);

    /**
     * Finds the active runtime via {@link ServiceLoader}.
     * @return the runtime
     * @throws IllegalStateException if no adapter is installed (e.g. running outside the game)
     */
    static KeystoneRuntime get() { return Holder.INSTANCE; }

    /** Lazy holder. */
    final class Holder {
        private Holder() {}
        static final KeystoneRuntime INSTANCE = load();
        private static KeystoneRuntime load() {
            Iterator<KeystoneRuntime> it = ServiceLoader.load(KeystoneRuntime.class).iterator();
            if (!it.hasNext()) throw new IllegalStateException("No Keystone runtime found: is this running inside the Keystone loader?");
            return it.next();
        }
    }
}
