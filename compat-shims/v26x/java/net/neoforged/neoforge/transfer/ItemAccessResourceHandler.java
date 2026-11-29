package net.neoforged.neoforge.transfer;

import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * A handler whose contents live in the components of an item reached through an {@link ItemAccess} (a backpack, a
 * tank item, ...). A change replaces one item of the access with an updated copy.
 */
public abstract class ItemAccessResourceHandler<T extends Resource> implements ResourceHandler<T> {
    protected final ItemAccess itemAccess;
    protected final int size;
    protected ItemAccessResourceHandler(ItemAccess itemAccess, int size) { this.itemAccess = itemAccess; this.size = size; }
    protected abstract T getResourceFrom(ItemResource accessResource, int index);
    protected abstract int getAmountFrom(ItemResource accessResource, int index);
    protected abstract ItemResource update(ItemResource accessResource, int index, T newResource, int newAmount);
    @Override public boolean isValid(int index, T resource) { return true; }
    protected abstract int getCapacity(int index, T resource);
    @Override public int size() { return size; }
    @Override public T getResource(int index) { return getResourceFrom(itemAccess.getResource(), index); }
    @Override public long getAmountAsLong(int index) { return getAmountFrom(itemAccess.getResource(), index); }
    @Override public long getCapacityAsLong(int index, T resource) { return getCapacity(index, resource); }

    @Override public int insert(int index, T resource, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        ItemResource acc = itemAccess.getResource();
        if (amount == 0 || acc.isEmpty() || itemAccess.getAmount() == 0 || !isValid(index, resource)) return 0;
        T cur = getResourceFrom(acc, index); int have = getAmountFrom(acc, index);
        if (have > 0 && !cur.equals(resource)) return 0;
        int n = Math.min(amount, getCapacity(index, resource) - have);
        if (n <= 0) return 0;
        ItemResource updated = update(acc, index, resource, have + n);
        return updated != null && itemAccess.exchange(updated, 1, tx) == 1 ? n : 0;
    }

    @Override public int extract(int index, T resource, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        ItemResource acc = itemAccess.getResource();
        if (amount == 0 || acc.isEmpty() || itemAccess.getAmount() == 0) return 0;
        T cur = getResourceFrom(acc, index); int have = getAmountFrom(acc, index);
        if (have == 0 || !cur.equals(resource)) return 0;
        int n = Math.min(amount, have);
        ItemResource updated = update(acc, index, resource, have - n);
        return updated != null && itemAccess.exchange(updated, 1, tx) == 1 ? n : 0;
    }
}
