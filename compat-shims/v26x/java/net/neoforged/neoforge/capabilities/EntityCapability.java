package net.neoforged.neoforge.capabilities;

import java.util.*;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.*;
public final class EntityCapability<T, C> extends BaseCapability<T, C> {
    private static final Map<Identifier, EntityCapability<?, ?>> ALL = new HashMap<>();
    final Map<EntityType<?>, List<ICapabilityProvider<Entity, C, T>>> providers = new IdentityHashMap<>();
    private EntityCapability(Identifier n, Class<T> t, Class<C> c) { super(n, t, c); }
    @SuppressWarnings("unchecked")
    public static synchronized <T, C> EntityCapability<T, C> create(Identifier n, Class<T> t, Class<C> c) { return (EntityCapability<T, C>) ALL.computeIfAbsent(n, k -> new EntityCapability<>(n, t, c)); }
    public static <T> EntityCapability<T, Direction> createSided(Identifier n, Class<T> t) { return create(n, t, Direction.class); }
    public static <T> EntityCapability<T, Void> createVoid(Identifier n, Class<T> t) { return create(n, t, Void.class); }
    public T getCapability(Entity e, C ctx) {
        List<ICapabilityProvider<Entity, C, T>> ps = providers.get(e.getType());
        if (ps != null) for (ICapabilityProvider<Entity, C, T> p : ps) { T r = p.getCapability(e, ctx); if (r != null) return r; }
        @SuppressWarnings("unchecked") T vanilla = (T) dev.keystone.compat.neoforge.VanillaCapabilities.entity(this, e, ctx);
        return vanilla;
    }
}
