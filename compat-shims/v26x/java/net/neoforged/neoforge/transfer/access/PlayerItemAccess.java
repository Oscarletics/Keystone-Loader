package net.neoforged.neoforge.transfer.access;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** One slot of a player: inserting a different item puts it in the inventory (or drops it), like a bucket being filled. */
class PlayerItemAccess implements ItemAccess {
    private final PlayerInventoryWrapper inventory;
    private final ResourceHandler<ItemResource> slot;
    public PlayerItemAccess(PlayerInventoryWrapper inventory, ResourceHandler<ItemResource> slot) { this.inventory = inventory; this.slot = slot; }
    @Override public ItemResource getResource() { return slot.getResource(0); }
    @Override public int getAmount() { return slot.getAmountAsInt(0); }
    @Override public int insert(ItemResource r, int amount, TransactionContext tx) {
        int in = slot.insert(0, r, amount, tx);
        if (in < amount) inventory.placeItemBackInInventory(r, amount - in, tx);
        return amount;
    }
    @Override public int extract(ItemResource r, int amount, TransactionContext tx) { return slot.extract(0, r, amount, tx); }
}
