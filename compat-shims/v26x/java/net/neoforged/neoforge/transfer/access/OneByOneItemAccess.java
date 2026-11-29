package net.neoforged.neoforge.transfer.access;

import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Wraps an access so that it reports and moves at most one item at a time. */
class OneByOneItemAccess implements ItemAccess {
    private final ItemAccess delegate;
    OneByOneItemAccess(ItemAccess delegate) { this.delegate = delegate; }
    @Override public ItemResource getResource() { return delegate.getResource(); }
    @Override public int getAmount() { return Math.min(1, delegate.getAmount()); }
    @Override public int insert(ItemResource r, int amount, TransactionContext tx) { return delegate.insert(r, Math.min(1, amount), tx); }
    @Override public int extract(ItemResource r, int amount, TransactionContext tx) { return delegate.extract(r, Math.min(1, amount), tx); }
    @Override public int exchange(ItemResource r, int amount, TransactionContext tx) { return delegate.exchange(r, Math.min(1, amount), tx); }
    @Override public ItemAccess oneByOne() { return this; }
}
