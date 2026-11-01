package net.neoforged.neoforge.registries;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ItemLike;
public class DeferredItem<T extends Item> extends DeferredHolder<Item, T> implements ItemLike {
    protected DeferredItem(ResourceKey<Item> key) { super(key); }
    public static <T extends Item> DeferredItem<T> createItem(ResourceKey<Item> key) { return new DeferredItem<>(key); }
    public static <T extends Item> DeferredItem<T> createItem(net.minecraft.resources.ResourceLocation id) { return createItem(ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, id)); }
    public ItemStack toStack() { return new ItemStack(get()); }
    public ItemStack toStack(int n) { return new ItemStack(get(), n); }
    @Override public Item asItem() { return get(); }
}
