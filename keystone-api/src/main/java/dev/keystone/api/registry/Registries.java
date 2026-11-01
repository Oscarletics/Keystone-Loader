package dev.keystone.api.registry;

import dev.keystone.api.block.Block;
import dev.keystone.api.block.BlockDefinition;
import dev.keystone.api.item.Item;
import dev.keystone.api.item.ItemDefinition;
import dev.keystone.api.spi.KeystoneRuntime;

/** Entry point to the built-in registries. */
public final class Registries {
    private Registries() {}
    /**
     * @return the block registry
     */
    public static Registry<BlockDefinition, Block> blocks() { return KeystoneRuntime.get().blocks(); }
    /**
     * @return the item registry
     */
    public static Registry<ItemDefinition, Item> items() { return KeystoneRuntime.get().items(); }
}
