package net.neoforged.neoforge.transfer.access;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Creative mode: the item is never used up; new items are added to the inventory if it doesn't have them yet. */
class InfiniteMaterialsItemAccess implements ItemAccess {
    private final PlayerInventoryWrapper inventory;
    private final ItemResource resource;
    InfiniteMaterialsItemAccess(PlayerInventoryWrapper inventory, ItemStack stack) { this.inventory = inventory; this.resource = ItemResource.of(stack); }
    @Override public ItemResource getResource() { return resource; }
    @Override public int getAmount() { return resource.isEmpty() ? 0 : Integer.MAX_VALUE; }
    @Override public int insert(ItemResource r, int amount, TransactionContext tx) {
        boolean has = false;
        for (int i = 0; i < inventory.size(); i++) if (r.equals(inventory.getResource(i))) { has = true; break; }
        if (!has) inventory.insert(r, 1, tx);
        return amount;
    }
    @Override public int extract(ItemResource r, int amount, TransactionContext tx) { return r.equals(resource) ? amount : 0; }
}
