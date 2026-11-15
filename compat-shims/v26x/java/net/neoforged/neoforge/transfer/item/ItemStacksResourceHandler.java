package net.neoforged.neoforge.transfer.item;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.StacksResourceHandler;

/** Item storage in a list of ItemStacks (the usual block entity inventory). */
public class ItemStacksResourceHandler extends StacksResourceHandler<ItemStack, ItemResource> {
    public ItemStacksResourceHandler(int size) { super(size, ItemStack.EMPTY, ItemStack.OPTIONAL_CODEC); }
    public ItemStacksResourceHandler(NonNullList<ItemStack> stacks) { super(stacks, ItemStack.EMPTY, ItemStack.OPTIONAL_CODEC); }
    @Override public ItemResource getResourceFrom(ItemStack s) { return ItemResource.of(s); }
    @Override public int getAmountFrom(ItemStack s) { return s.getCount(); }
    @Override protected ItemStack getStackFrom(ItemResource r, int amount) { return r.toStack(amount); }
    @Override protected int getCapacity(int index, ItemResource r) { return r.isEmpty() ? Item.ABSOLUTE_MAX_STACK_SIZE : r.getMaxStackSize(); }
    @Override protected ItemStack copyOf(ItemStack s) { return s.copy(); }
    @Override public boolean matches(ItemStack s, ItemResource r) { return r.matches(s); }
}
