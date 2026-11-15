package net.neoforged.neoforge.transfer.access;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** One index of an item handler (non-strict: new items may go anywhere in the handler's parent index only). */
class HandlerItemAccess implements ItemAccess {
    private final ResourceHandler<ItemResource> slot;
    private final boolean strict;
    HandlerItemAccess(ResourceHandler<ItemResource> slot, boolean strict) { this.slot = slot; this.strict = strict; }
    @Override public ItemResource getResource() { return slot.getResource(0); }
    @Override public int getAmount() { return slot.getAmountAsInt(0); }
    @Override public int insert(ItemResource r, int amount, TransactionContext tx) { return slot.insert(0, r, amount, tx); }
    @Override public int extract(ItemResource r, int amount, TransactionContext tx) { return slot.extract(0, r, amount, tx); }
}
