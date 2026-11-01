package dev.keystone.api.item;

import dev.keystone.api.Identifier;
import dev.keystone.api.spi.KeystoneRuntime;

/** An item type. */
public interface Item {
    /**
     * @return registry id
     */
    Identifier id();
    /**
     * @return max stack size
     */
    int maxStackSize();
    /**
     * @param count count
     * @return a new stack of this item
     */
    default ItemStack stack(int count) { return KeystoneRuntime.get().createStack(this, count); }
}
