package net.fabricmc.fabric.api.lookup.v1.item;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** Finds an API instance (e.g. the fluid storage of a bucket) for an item stack; providers register per item or as fallback. */
public interface ItemApiLookup<A, C> {
    @SuppressWarnings("unchecked")
    static <A, C> ItemApiLookup<A, C> get(ResourceLocation id, Class<A> apiClass, Class<C> contextClass) {
        return (ItemApiLookup<A, C>) Impl.LOOKUPS.computeIfAbsent(id, k -> new Impl<A, C>(id, apiClass, contextClass));
    }
    A find(ItemStack stack, C context);
    void registerSelf(ItemLike... items);
    void registerForItems(ItemApiProvider<A, C> provider, ItemLike... items);
    void registerFallback(ItemApiProvider<A, C> provider);
    ResourceLocation getId();
    Class<A> apiClass();
    Class<C> contextClass();
    ItemApiProvider<A, C> getProvider(Item item);

    @FunctionalInterface interface ItemApiProvider<A, C> { A find(ItemStack stack, C context); }

    /** Keystone implementation. */
    final class Impl<A, C> implements ItemApiLookup<A, C> {
        static final Map<ResourceLocation, ItemApiLookup<?, ?>> LOOKUPS = new ConcurrentHashMap<>();
        private final ResourceLocation id; private final Class<A> api; private final Class<C> ctx;
        private final Map<Item, ItemApiProvider<A, C>> items = new IdentityHashMap<>();
        private final List<ItemApiProvider<A, C>> fallbacks = new ArrayList<>();
        Impl(ResourceLocation id, Class<A> api, Class<C> ctx) { this.id = id; this.api = api; this.ctx = ctx; }
        @Override public synchronized A find(ItemStack stack, C context) {
            ItemApiProvider<A, C> p = items.get(stack.getItem());
            if (p != null) { A a = p.find(stack, context); if (a != null) return a; }
            for (ItemApiProvider<A, C> f : fallbacks) { A a = f.find(stack, context); if (a != null) return a; }
            return null;
        }
        @Override public void registerSelf(ItemLike... is) { registerForItems((s, c) -> api.isInstance(s.getItem()) ? api.cast(s.getItem()) : null, is); }
        @Override public synchronized void registerForItems(ItemApiProvider<A, C> p, ItemLike... is) { for (ItemLike i : is) items.put(i.asItem(), p); }
        @Override public synchronized void registerFallback(ItemApiProvider<A, C> p) { fallbacks.add(p); }
        @Override public ResourceLocation getId() { return id; }
        @Override public Class<A> apiClass() { return api; }
        @Override public Class<C> contextClass() { return ctx; }
        @Override public synchronized ItemApiProvider<A, C> getProvider(Item item) { return items.get(item); }
    }
}
