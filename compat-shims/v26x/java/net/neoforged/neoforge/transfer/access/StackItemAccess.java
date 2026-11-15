package net.neoforged.neoforge.transfer.access;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Access to a bare ItemStack: its count can change and same-count exchanges swap its contents. */
class StackItemAccess extends SnapshotJournal<ItemStack> implements ItemAccess {
    private ItemStack stack;
    public StackItemAccess(ItemStack stack) { this.stack = stack; }
    @Override public ItemResource getResource() { return ItemResource.of(stack); }
    @Override public int getAmount() { return stack.getCount(); }
    @Override public int insert(ItemResource r, int amount, TransactionContext tx) {
        if (stack.isEmpty() || !r.matches(stack)) return 0;
        int n = Math.min(amount, stack.getMaxStackSize() - stack.getCount());
        if (n <= 0) return 0;
        updateSnapshots(tx); stack.grow(n); return n;
    }
    @Override public int extract(ItemResource r, int amount, TransactionContext tx) {
        if (stack.isEmpty() || !r.matches(stack)) return 0;
        int n = Math.min(amount, stack.getCount());
        updateSnapshots(tx); stack.shrink(n); return n;
    }
    /** A whole-stack exchange keeps the count and takes the new item's components (the item type itself can't change in place). */
    @Override public int exchange(ItemResource newResource, int amount, TransactionContext tx) {
        if (stack.isEmpty() || amount != stack.getCount() || newResource.getItem() != stack.getItem()) return ItemAccess.super.exchange(newResource, amount, tx);
        updateSnapshots(tx);
        stack.applyComponents(newResource.getComponentsPatch());
        return amount;
    }
    @Override protected ItemStack createSnapshot() { return stack.copy(); }
    @Override protected void revertToSnapshot(ItemStack s) {
        stack.setCount(s.getCount());
        if (!s.isEmpty()) stack.applyComponents(s.getComponentsPatch());
    }
}
