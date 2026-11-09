package net.neoforged.neoforge.registries;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
public class DeferredBlock<T extends Block> extends DeferredHolder<Block, T> implements ItemLike {
    protected DeferredBlock(ResourceKey<Block> key) { super(key); }
    public static <T extends Block> DeferredBlock<T> createBlock(ResourceKey<Block> key) { return new DeferredBlock<>(key); }
    public static <T extends Block> DeferredBlock<T> createBlock(net.minecraft.resources.ResourceLocation id) { return createBlock(ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, id)); }
    public ItemStack toStack() { return new ItemStack(get()); }
    //26x public ItemStack toStack(int n) { return new ItemStack(get(), n); }
    @Override public Item asItem() { return get().asItem(); }
}
