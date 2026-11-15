package dev.keystone.compat.neoforge;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.RegistryValidator;
import net.minecraft.resources.ResourceKey;

/** Appends modded data pack registries to vanilla's loader lists (made mutable by RegistryDataLoaderMixin). */
public final class DatapackRegistries {
    private DatapackRegistries() {}
    /** Set by RegistrySynchronizationMixin: the mutable copy of vanilla's networkable registry set. */
    public static Set<ResourceKey<? extends Registry<?>>> networkable;

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T> void addWorld(RegistryDataLoader.RegistryData<T> d, Codec<T> networkCodec) {
        add(RegistryDataLoader.WORLD_REGISTRIES, d);
        if (networkCodec != null) {
            add(RegistryDataLoader.SYNCHRONIZED_REGISTRIES, new RegistryDataLoader.RegistryData<>(d.key(), networkCodec, RegistryValidator.none()));
            if (networkable != null) networkable.add((ResourceKey) d.key());
        }
    }
    public static <T> void addReloadable(RegistryDataLoader.RegistryData<T> d) { add(RegistryDataLoader.RELOADABLE_REGISTRIES, d); }

    private static void add(List<RegistryDataLoader.RegistryData<?>> l, RegistryDataLoader.RegistryData<?> d) {
        l.removeIf(e -> e.key().equals(d.key()));
        l.add(d);
    }
}
