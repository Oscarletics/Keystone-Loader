package net.neoforged.neoforge.registries;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.Registry;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import dev.keystone.compat.neoforge.DatapackRegistries;

/** Keystone: vanilla's loader lists are made mutable by a mixin; modded registries are appended to them. */
public final class DataPackRegistriesHooks {
    private static final Set<ResourceKey<?>> WORLD = new HashSet<>(), RELOADABLE = new HashSet<>(), SYNCED = new HashSet<>();
    private DataPackRegistriesHooks() {}

    public static List<RegistryDataLoader.RegistryData<?>> captureWorldRegistries(List<RegistryDataLoader.RegistryData<?>> l) { return l; }
    public static List<RegistryDataLoader.RegistryData<?>> captureReloadableRegistries(List<RegistryDataLoader.RegistryData<?>> l) { return l; }
    public static List<RegistryDataLoader.RegistryData<?>> captureSyncedRegistries(List<RegistryDataLoader.RegistryData<?>> l) { return l; }

    static <T> void addWorldRegistry(NewDatapackRegistryEvent.RegistryData<T> d) {
        WORLD.add(d.loaderData().key());
        DatapackRegistries.addWorld(d.loaderData(), d.networkCodec());
        if (d.networkCodec() != null) SYNCED.add(d.loaderData().key());
    }
    static <T> void addReloadableRegistry(NewDatapackRegistryEvent.RegistryData<T> d) {
        RELOADABLE.add(d.loaderData().key());
        DatapackRegistries.addReloadable(d.loaderData());
    }
    public static Stream<RegistryDataLoader.RegistryData<?>> getWorldRegistriesWithDimensions() {
        return Stream.concat(DatapackRegistries.list("WORLD_REGISTRIES", "WORLDGEN_REGISTRIES").stream(), RegistryDataLoader.DIMENSION_REGISTRIES.stream());
    }
    public static boolean isWorldRegistry(ResourceKey<? extends Registry<?>> k) {
        return WORLD.contains(k) || DatapackRegistries.list("WORLD_REGISTRIES", "WORLDGEN_REGISTRIES").stream().anyMatch(d -> d.key().equals(k));
    }
    public static boolean isReloadableRegistry(ResourceKey<? extends Registry<?>> k) {
        java.util.List<RegistryDataLoader.RegistryData<?>> l = DatapackRegistries.listOrNull("RELOADABLE_REGISTRIES");
        return RELOADABLE.contains(k) || (l != null && l.stream().anyMatch(d -> d.key().equals(k)));
    }
    public static boolean isSyncedRegistry(ResourceKey<? extends Registry<?>> k) {
        return SYNCED.contains(k) || RegistryDataLoader.SYNCHRONIZED_REGISTRIES.stream().anyMatch(d -> d.key().equals(k));
    }
}
