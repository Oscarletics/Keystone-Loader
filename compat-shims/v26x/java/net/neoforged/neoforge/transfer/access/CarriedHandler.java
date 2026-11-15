package net.neoforged.neoforge.transfer.access;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** The item on a menu's cursor as a one-index handler (Keystone helper). */
final class CarriedHandler extends SnapshotJournal<ItemStack> implements ResourceHandler<ItemResource> {
    private final AbstractContainerMenu menu;
    CarriedHandler(AbstractContainerMenu menu) { this.menu = menu; }
    @Override public int size() { return 1; }
    @Override public ItemResource getResource(int i) { return ItemResource.of(menu.getCarried()); }
    @Override public long getAmountAsLong(int i) { return menu.getCarried().getCount(); }
    @Override public long getCapacityAsLong(int i, ItemResource r) { return r.isEmpty() ? 99 : r.getMaxStackSize(); }
    @Override public boolean isValid(int i, ItemResource r) { return true; }
    @Override public int insert(int i, ItemResource r, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(r, amount);
        ItemStack c = menu.getCarried();
        if (!c.isEmpty() && !r.matches(c)) return 0;
        int n = Math.min(amount, r.getMaxStackSize() - c.getCount());
        if (n <= 0) return 0;
        updateSnapshots(tx); menu.setCarried(r.toStack(c.getCount() + n)); return n;
    }
    @Override public int extract(int i, ItemResource r, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(r, amount);
        ItemStack c = menu.getCarried();
        if (c.isEmpty() || !r.matches(c)) return 0;
        int n = Math.min(amount, c.getCount());
        updateSnapshots(tx); menu.setCarried(n == c.getCount() ? ItemStack.EMPTY : r.toStack(c.getCount() - n)); return n;
    }
    @Override protected ItemStack createSnapshot() { return menu.getCarried().copy(); }
    @Override protected void revertToSnapshot(ItemStack s) { menu.setCarried(s); }
}
