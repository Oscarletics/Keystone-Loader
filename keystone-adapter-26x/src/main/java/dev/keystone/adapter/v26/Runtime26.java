package dev.keystone.adapter.v26;

import dev.keystone.api.Identifier;
import dev.keystone.api.block.Block;
import dev.keystone.api.block.BlockDefinition;
import dev.keystone.api.item.Item;
import dev.keystone.api.item.ItemDefinition;
import dev.keystone.api.item.ItemStack;
import dev.keystone.api.registry.Registry;
import dev.keystone.api.registry.RegistryRef;
import dev.keystone.api.spi.KeystoneRuntime;

import java.util.*;

/**
 * 26.x runtime. Groundwork: registrations are recorded and validated; inserting them into the
 * game's registries (unfreeze + register before freeze) is the next phase-2 step.
 */
public final class Runtime26 implements KeystoneRuntime {
    static String currentMod = "minecraft";

    /** Records definitions per id. */
    static final class Deferred<D, T> implements Registry<D, T> {
        final Identifier id; final Map<Identifier, D> pending = new LinkedHashMap<>();
        Deferred(Identifier id) { this.id = id; }
        @Override public Identifier id() { return id; }
        @Override public RegistryRef<T> register(String path, D def) {
            Identifier key = Identifier.of(currentMod, path);
            if (pending.putIfAbsent(key, Objects.requireNonNull(def)) != null) throw new IllegalArgumentException("Duplicate registration " + key);
            return new RegistryRef<T>() {
                public Identifier id() { return key; }
                public boolean isBound() { return false; }
                public T get() { throw new IllegalStateException(key + " is not bound yet (26.x registry injection is not implemented)"); }
            };
        }
        @Override public Optional<T> get(Identifier i) { return Optional.empty(); }
    }

    static final Deferred<BlockDefinition, Block> BLOCKS = new Deferred<>(Identifier.of("minecraft", "block"));
    static final Deferred<ItemDefinition, Item> ITEMS = new Deferred<>(Identifier.of("minecraft", "item"));

    @Override public Registry<BlockDefinition, Block> blocks() { return BLOCKS; }
    @Override public Registry<ItemDefinition, Item> items() { return ITEMS; }
    @Override public ItemStack createStack(Item item, int count) { throw new UnsupportedOperationException("ItemStack bridging not implemented yet"); }
}
