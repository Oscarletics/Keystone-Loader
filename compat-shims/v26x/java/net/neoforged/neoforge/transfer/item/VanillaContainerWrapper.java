package net.neoforged.neoforge.transfer.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** A vanilla {@link Container} as an item resource handler; changes are written straight to the container and undone on abort. */
public class VanillaContainerWrapper implements ResourceHandler<ItemResource> {
    private static final Map<Container, VanillaContainerWrapper> CACHE = new WeakHashMap<>();
    protected final Container container;
    private final List<SlotJournal> journals = new ArrayList<>();
    private final SetChangedJournal setChanged = new SetChangedJournal();

    protected VanillaContainerWrapper(Container container) { this.container = container; }

    public static ResourceHandler<ItemResource> of(Container c) {
        if (c instanceof Inventory inv) return PlayerInventoryWrapper.of(inv);
        synchronized (CACHE) { return CACHE.computeIfAbsent(c, VanillaContainerWrapper::new); }
    }

    public static ResourceHandler<ItemResource> ofUncached(Container c) { return c instanceof Inventory inv ? PlayerInventoryWrapper.of(inv) : new VanillaContainerWrapper(c); }

    @Override public int size() { return container.getContainerSize(); }

    @Override public int insert(int index, ItemResource r, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(r, amount);
        if (amount == 0 || !isValid(index, r)) return 0;
        ItemStack cur = container.getItem(index);
        if (!cur.isEmpty() && !r.matches(cur)) return 0;
        int n = Math.min(amount, (int) getCapacityAsLong(index, r) - cur.getCount());
        if (n <= 0) return 0;
        journal(index).updateSnapshots(tx);
        setChanged.updateSnapshots(tx);
        container.setItem(index, r.toStack(cur.getCount() + n));
        return n;
    }

    @Override public int extract(int index, ItemResource r, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(r, amount);
        if (amount == 0) return 0;
        ItemStack cur = container.getItem(index);
        if (cur.isEmpty() || !r.matches(cur)) return 0;
        int n = Math.min(amount, cur.getCount());
        journal(index).updateSnapshots(tx);
        setChanged.updateSnapshots(tx);
        container.setItem(index, n == cur.getCount() ? ItemStack.EMPTY : r.toStack(cur.getCount() - n));
        return n;
    }

    @Override public ItemResource getResource(int index) { return ItemResource.of(container.getItem(index)); }
    @Override public long getAmountAsLong(int index) { return container.getItem(index).getCount(); }
    @Override public long getCapacityAsLong(int index, ItemResource r) { return r.isEmpty() ? container.getMaxStackSize() : container.getMaxStackSize(r.toStack()); }
    @Override public boolean isValid(int index, ItemResource r) { return r.isEmpty() || container.canPlaceItem(index, r.toStack()); }
    @Override public String toString() { return "VanillaContainerWrapper[" + container + "]"; }

    private SlotJournal journal(int index) {
        while (journals.size() <= index) journals.add(new SlotJournal(journals.size()));
        return journals.get(index);
    }

    private final class SlotJournal extends SnapshotJournal<ItemStack> {
        private final int index;
        SlotJournal(int index) { this.index = index; }
        @Override protected ItemStack createSnapshot() { return container.getItem(index).copy(); }
        @Override protected void revertToSnapshot(ItemStack s) { container.setItem(index, s); }
    }

    private final class SetChangedJournal extends SnapshotJournal<Void> {
        @Override protected Void createSnapshot() { return null; }
        @Override protected void revertToSnapshot(Void v) {}
        @Override protected void onRootCommit(Void v) { container.setChanged(); }
    }
}
