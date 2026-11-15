package net.neoforged.neoforge.transfer.item;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** ItemStack-flavoured helpers for item resource handlers. */
public final class ItemUtil {
    private ItemUtil() {}
    public static ItemStack getStack(ResourceHandler<ItemResource> h, int index) { return h.getResource(index).toStack(h.getAmountAsInt(index)); }
    public static ItemStack insertItemReturnRemaining(ResourceHandler<ItemResource> h, ItemStack stack, boolean stacking, TransactionContext tx) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemResource r = ItemResource.of(stack);
        int in = stacking ? ResourceHandlerUtil.insertStacking(h, r, stack.getCount(), tx) : h.insert(r, stack.getCount(), tx);
        return stack.copyWithCount(stack.getCount() - in);
    }
    public static ItemStack insertItemReturnRemaining(ResourceHandler<ItemResource> h, int index, ItemStack stack, boolean stacking, TransactionContext tx) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        int in = h.insert(index, ItemResource.of(stack), stack.getCount(), tx);
        return stack.copyWithCount(stack.getCount() - in);
    }
}
