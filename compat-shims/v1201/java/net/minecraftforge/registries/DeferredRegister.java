package net.minecraftforge.registries;

import java.util.*;
import java.util.function.*;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.*;
import net.minecraftforge.eventbus.api.IEventBus;

/** Collects registrations and performs them when Keystone finishes constructing Forge mods. */
public class DeferredRegister<T> {
    private static final List<DeferredRegister<?>> PENDING = new ArrayList<>();
    private final ResourceKey<? extends Registry<T>> registryKey;
    private final String modid;
    private final Map<RegistryObject<T>, Supplier<? extends T>> entries = new LinkedHashMap<>();
    private boolean registered, seenBus;

    private DeferredRegister(ResourceKey<? extends Registry<T>> key, String modid) { registryKey = key; this.modid = modid; }
    public static <B> DeferredRegister<B> create(IForgeRegistry<B> reg, String modid) { return new DeferredRegister<>(reg.getRegistryKey(), modid); }
    public static <B> DeferredRegister<B> create(ResourceKey<? extends Registry<B>> key, String modid) { return new DeferredRegister<>(key, modid); }
    public static <B> DeferredRegister<B> create(ResourceLocation registry, String modid) { return new DeferredRegister<>(ResourceKey.createRegistryKey(registry), modid); }
    public static <B> DeferredRegister<B> createOptional(ResourceKey<? extends Registry<B>> key, String modid) { return create(key, modid); }

    @SuppressWarnings("unchecked")
    public <I extends T> RegistryObject<I> register(String name, Supplier<? extends I> sup) {
        if (registered) throw new IllegalStateException("Cannot register " + name + " after its DeferredRegister was registered");
        ResourceLocation id = new ResourceLocation(modid, name);
        RegistryObject<I> ro = RegistryObject.create(id, registryKey.location(), modid);
        if (entries.putIfAbsent((RegistryObject<T>) ro, sup) != null) throw new IllegalArgumentException("Duplicate registration " + name);
        return ro;
    }
    public void register(IEventBus bus) {
        if (seenBus) throw new IllegalStateException("DeferredRegister for " + registryKey.location() + " registered twice");
        seenBus = true;
        synchronized (PENDING) { PENDING.add(this); }
    }
    public Collection<RegistryObject<T>> getEntries() { return Collections.unmodifiableSet(entries.keySet()); }
    public ResourceKey<? extends Registry<T>> getRegistryKey() { return registryKey; }
    public ResourceLocation getRegistryName() { return registryKey.location(); }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void doRegister() {
        registered = true;
        Registry<T> reg = (Registry<T>) BuiltInRegistries.REGISTRY.get(registryKey.location());
        if (reg == null) { dev.keystone.loader.KeystoneLoader.logError("DeferredRegister: registry " + registryKey.location() + " (" + modid + ") is not a built-in registry; Keystone only supports built-in registries"); return; }
        for (Map.Entry<RegistryObject<T>, Supplier<? extends T>> e : entries.entrySet()) Registry.register((Registry) reg, e.getKey().getId(), e.getValue().get());
    }

    /** Called by Keystone: performs every pending DeferredRegister (blocks, fluids, items first). */
    public static void keystone$registerAll() {
        List<DeferredRegister<?>> list;
        synchronized (PENDING) { list = new ArrayList<>(PENDING); PENDING.clear(); }
        List<String> first = Arrays.asList("minecraft:block", "minecraft:fluid", "minecraft:item");
        list.sort(Comparator.comparingInt(d -> { int i = first.indexOf(d.registryKey.location().toString()); return i < 0 ? first.size() : i; }));
        for (DeferredRegister<?> d : list) d.doRegister();
    }
}
