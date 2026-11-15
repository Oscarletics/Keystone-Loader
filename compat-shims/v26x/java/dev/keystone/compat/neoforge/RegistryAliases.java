package dev.keystone.compat.neoforge;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/** NeoForge registry aliases (old id -> new id), consulted by MappedRegistryAliasMixin when an id is unknown. */
public final class RegistryAliases {
    private static final Map<ResourceKey<?>, Map<Identifier, Identifier>> ALIASES = new ConcurrentHashMap<>();
    private RegistryAliases() {}

    public static void add(ResourceKey<? extends Registry<?>> registry, Identifier from, Identifier to) {
        if (from.equals(to)) return;
        ALIASES.computeIfAbsent(registry, k -> new ConcurrentHashMap<>()).put(from, to);
    }

    /** Follows the alias chain (bounded, so a cycle cannot loop); returns {@code id} when there is no alias. */
    public static Identifier resolve(ResourceKey<?> registry, Identifier id) {
        Map<Identifier, Identifier> m = ALIASES.get(registry);
        if (m == null || id == null) return id;
        Identifier cur = id;
        for (int i = 0; i < 16; i++) { Identifier n = m.get(cur); if (n == null) break; cur = n; }
        return cur;
    }

    public static boolean any(ResourceKey<?> registry) { return ALIASES.containsKey(registry); }
}
