package net.minecraftforge.registries;

import java.util.*;
import net.minecraft.core.Registry;
import net.minecraft.resources.*;
/** A Forge registry view over a vanilla built-in registry. */
public interface IForgeRegistry<V> extends Iterable<V> {
    ResourceKey<Registry<V>> getRegistryKey();
    ResourceLocation getRegistryName();
    void register(String key, V value);
    void register(ResourceLocation key, V value);
    boolean containsKey(ResourceLocation key);
    boolean containsValue(V value);
    boolean isEmpty();
    V getValue(ResourceLocation key);
    ResourceLocation getKey(V value);
    Optional<ResourceKey<V>> getResourceKey(V value);
    Set<ResourceLocation> getKeys();
    Collection<V> getValues();
    Set<Map.Entry<ResourceKey<V>, V>> getEntries();
    Optional<net.minecraft.core.Holder<V>> getHolder(ResourceLocation key);
    Optional<net.minecraft.core.Holder<V>> getHolder(V value);
}
