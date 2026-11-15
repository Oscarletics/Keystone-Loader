package dev.keystone.compat.neoforge;

import com.mojang.serialization.Lifecycle;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.*;
/** Registries that are not vanilla built-ins (NeoForge's own and mod-made ones) live here, unsynced. */
public final class ModRegistries {
    private static final Map<ResourceLocation, Registry<?>> SIDE = new ConcurrentHashMap<>();
    private ModRegistries() {}
    private static Map<ResourceLocation, Registry<?>> builtIn;
    /** Built-in registries by name, read from BuiltInRegistries' fields (the root registry's holders may not be bound yet). */
    private static synchronized Map<ResourceLocation, Registry<?>> builtIn() {
        if (builtIn == null) {
            Map<ResourceLocation, Registry<?>> m = new java.util.LinkedHashMap<>();
            for (java.lang.reflect.Field f : BuiltInRegistries.class.getFields())
                if (Registry.class.isAssignableFrom(f.getType()) && java.lang.reflect.Modifier.isStatic(f.getModifiers()))
                    try { Registry<?> r = (Registry<?>) f.get(null); if (r != null) m.put(r.key().location(), r); } catch (IllegalAccessException ignored) {}
            builtIn = m;
        }
        return builtIn;
    }
    @SuppressWarnings("unchecked")
    public static <T> Registry<T> get(ResourceKey<? extends Registry<T>> key) {
        Registry<T> r = (Registry<T>) builtIn().get(key.location());
        return r != null ? r : (Registry<T>) SIDE.computeIfAbsent(key.location(), k -> new MappedRegistry<>(key, Lifecycle.stable()));
    }
    /** A mod-made registry (RegistryBuilder): defaulted when it names a default entry. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T> Registry<T> create(ResourceKey<? extends Registry<T>> key, ResourceLocation defaultKey, boolean intrusive) {
        Registry<T> b = (Registry<T>) builtIn().get(key.location());
        if (b != null) return b;
        return (Registry<T>) SIDE.computeIfAbsent(key.location(), k -> defaultKey != null
            ? new DefaultedMappedRegistry(defaultKey.toString(), (ResourceKey) key, Lifecycle.stable(), intrusive)
            : new MappedRegistry(key, Lifecycle.stable(), intrusive));
    }
    /** A registry a mod built itself (NewRegistryEvent.register). */
    public static void adopt(Registry<?> r) { if (!builtIn().containsKey(r.key().location())) SIDE.putIfAbsent(r.key().location(), r); }
    /** @return built-in registries in declaration order (sounds and fluids before blocks, blocks before items) */
    public static java.util.Collection<Registry<?>> builtInRegistries() { return builtIn().values(); }
    public static boolean isSide(ResourceLocation id) { return !builtIn().containsKey(id); }
}
