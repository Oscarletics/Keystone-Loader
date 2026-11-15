package net.neoforged.neoforge.transfer;

import net.neoforged.neoforge.transfer.resource.Resource;

/** Sets an index of a handler directly, outside any transaction (used by menu slots). */
@FunctionalInterface
public interface IndexModifier<T extends Resource> {
    void set(int index, T resource, int amount);
}
