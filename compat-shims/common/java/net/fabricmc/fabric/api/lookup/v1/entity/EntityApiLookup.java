package net.fabricmc.fabric.api.lookup.v1.entity;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Finds an API instance for an entity. */
public interface EntityApiLookup<A, C> {
    @SuppressWarnings("unchecked")
    static <A, C> EntityApiLookup<A, C> get(ResourceLocation id, Class<A> apiClass, Class<C> contextClass) {
        return (EntityApiLookup<A, C>) Impl.LOOKUPS.computeIfAbsent(id, k -> new Impl<A, C>(id, apiClass, contextClass));
    }
    A find(Entity entity, C context);
    void registerForTypes(EntityApiProvider<A, C> provider, EntityType<?>... types);
    void registerFallback(EntityApiProvider<A, C> provider);
    ResourceLocation getId();

    @FunctionalInterface interface EntityApiProvider<A, C> { A find(Entity entity, C context); }

    /** Keystone implementation. */
    final class Impl<A, C> implements EntityApiLookup<A, C> {
        static final Map<ResourceLocation, EntityApiLookup<?, ?>> LOOKUPS = new ConcurrentHashMap<>();
        private final ResourceLocation id;
        private final Map<EntityType<?>, EntityApiProvider<A, C>> types = new IdentityHashMap<>();
        private final List<EntityApiProvider<A, C>> fallbacks = new ArrayList<>();
        Impl(ResourceLocation id, Class<A> api, Class<C> ctx) { this.id = id; }
        @Override public synchronized A find(Entity e, C c) {
            EntityApiProvider<A, C> p = types.get(e.getType());
            if (p != null) { A a = p.find(e, c); if (a != null) return a; }
            for (EntityApiProvider<A, C> f : fallbacks) { A a = f.find(e, c); if (a != null) return a; }
            return null;
        }
        @Override public synchronized void registerForTypes(EntityApiProvider<A, C> p, EntityType<?>... ts) { for (EntityType<?> t : ts) types.put(t, p); }
        @Override public synchronized void registerFallback(EntityApiProvider<A, C> p) { fallbacks.add(p); }
        @Override public ResourceLocation getId() { return id; }
    }
}
