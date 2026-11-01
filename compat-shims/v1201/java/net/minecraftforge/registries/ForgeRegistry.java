package net.minecraftforge.registries;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.*;
/** IForgeRegistry backed by a vanilla built-in registry. */
public class ForgeRegistry<V> implements IForgeRegistry<V> {
    private final ResourceKey<Registry<V>> key;
    public ForgeRegistry(ResourceKey<? extends Registry<V>> key) { @SuppressWarnings("unchecked") ResourceKey<Registry<V>> k = (ResourceKey<Registry<V>>) key; this.key = k; }
    @SuppressWarnings("unchecked") public Registry<V> vanilla() { return (Registry<V>) BuiltInRegistries.REGISTRY.get(key.location()); }
    public ResourceKey<Registry<V>> getRegistryKey() { return key; }
    public ResourceLocation getRegistryName() { return key.location(); }
    public void register(String k, V v) { register(new ResourceLocation(ModLoadingNamespace.get(), k), v); }
    public void register(ResourceLocation k, V v) { Registry.register(vanilla(), k, v); }
    public boolean containsKey(ResourceLocation k) { return vanilla().containsKey(k); }
    public boolean containsValue(V v) { return vanilla().getKey(v) != null; }
    public boolean isEmpty() { return vanilla().keySet().isEmpty(); }
    public V getValue(ResourceLocation k) { return vanilla().get(k); }
    public ResourceLocation getKey(V v) { return vanilla().getKey(v); }
    public Optional<ResourceKey<V>> getResourceKey(V v) { return vanilla().getResourceKey(v); }
    public Set<ResourceLocation> getKeys() { return vanilla().keySet(); }
    public Collection<V> getValues() { List<V> l = new ArrayList<>(); vanilla().forEach(l::add); return l; }
    public Set<Map.Entry<ResourceKey<V>, V>> getEntries() { return vanilla().entrySet(); }
    @SuppressWarnings({"unchecked", "rawtypes"}) public Optional<Holder<V>> getHolder(ResourceLocation k) { return (Optional) vanilla().getHolder(ResourceKey.create(key, k)); }
    @SuppressWarnings({"unchecked", "rawtypes"}) public Optional<Holder<V>> getHolder(V v) { return getResourceKey(v).flatMap(k -> (Optional) vanilla().getHolder(k)); }
    public Iterator<V> iterator() { return vanilla().iterator(); }
    static final class ModLoadingNamespace { static String get() { return net.minecraftforge.fml.ModLoadingContext.get().getActiveNamespace(); } }
}
