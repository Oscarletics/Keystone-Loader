package dev.keystone.compat.neoforge;

import com.mojang.serialization.Codec;
import java.lang.reflect.Field;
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
        add(list("WORLD_REGISTRIES", "WORLDGEN_REGISTRIES"), d);
        if (networkCodec != null) {
            add(list("SYNCHRONIZED_REGISTRIES"), new RegistryDataLoader.RegistryData<>(d.key(), networkCodec, RegistryValidator.none()));
            if (networkable != null) networkable.add((ResourceKey) d.key());
        }
    }
    public static <T> void addReloadable(RegistryDataLoader.RegistryData<T> d) {
        List<RegistryDataLoader.RegistryData<?>> l = listOrNull("RELOADABLE_REGISTRIES");
        if (l != null) add(l, d);
    }

    private static void add(List<RegistryDataLoader.RegistryData<?>> l, RegistryDataLoader.RegistryData<?> d) {
        l.removeIf(e -> e.key().equals(d.key()));
        l.add(d);
    }

    /** First existing static list field on {@link RegistryDataLoader}, or throw. */
    @SuppressWarnings("unchecked")
    public static List<RegistryDataLoader.RegistryData<?>> list(String... names) {
        List<RegistryDataLoader.RegistryData<?>> found = listOrNull(names);
        if (found == null) throw new IllegalStateException("RegistryDataLoader has none of " + java.util.Arrays.toString(names));
        return found;
    }

    @SuppressWarnings("unchecked")
    public static List<RegistryDataLoader.RegistryData<?>> listOrNull(String... names) {
        for (String name : names) {
            try {
                Field f = RegistryDataLoader.class.getDeclaredField(name);
                f.setAccessible(true);
                return (List<RegistryDataLoader.RegistryData<?>>) f.get(null);
            } catch (NoSuchFieldException ignored) {
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        return null;
    }
}
