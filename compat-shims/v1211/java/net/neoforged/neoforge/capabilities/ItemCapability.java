package net.neoforged.neoforge.capabilities;

import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
public final class ItemCapability<T, C> extends BaseCapability<T, C> {
    private static final Map<ResourceLocation, ItemCapability<?, ?>> ALL = new HashMap<>();
    final Map<Item, List<ICapabilityProvider<ItemStack, C, T>>> byItem = new IdentityHashMap<>();
    private ItemCapability(ResourceLocation n, Class<T> t, Class<C> c) { super(n, t, c); }
    @SuppressWarnings("unchecked")
    public static synchronized <T, C> ItemCapability<T, C> create(ResourceLocation n, Class<T> t, Class<C> c) { return (ItemCapability<T, C>) ALL.computeIfAbsent(n, k -> new ItemCapability<>(n, t, c)); }
    public static <T> ItemCapability<T, Void> createVoid(ResourceLocation n, Class<T> t) { return create(n, t, Void.class); }
    public T getCapability(ItemStack s, C ctx) {
        List<ICapabilityProvider<ItemStack, C, T>> ps = byItem.get(s.getItem());
        if (ps != null) for (ICapabilityProvider<ItemStack, C, T> p : ps) { T r = p.getCapability(s, ctx); if (r != null) return r; }
        return null;
    }
}
