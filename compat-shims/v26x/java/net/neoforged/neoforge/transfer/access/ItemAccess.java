package net.neoforged.neoforge.transfer.access;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Where an item lives (a hand, a slot, a stack, the cursor), so an item capability can change it: an item capability
 * gets this as its context. Keystone's implementation of NeoForge's transfer API.
 */
public interface ItemAccess {
    static ItemAccess forPlayerInteraction(Player player, InteractionHand hand) {
        if (player.hasInfiniteMaterials()) return forInfiniteMaterials(player, player.getItemInHand(hand));
        PlayerInventoryWrapper inv = PlayerInventoryWrapper.of(player);
        return new PlayerItemAccess(inv, inv.getHandSlot(hand));
    }
    static ItemAccess forInfiniteMaterials(Player player, ItemStack stack) { return new InfiniteMaterialsItemAccess(PlayerInventoryWrapper.of(player), stack); }
    static ItemAccess forPlayerCursor(Player player, AbstractContainerMenu menu) { return new PlayerItemAccess(PlayerInventoryWrapper.of(player), new CarriedHandler(menu)); }
    static ItemAccess forPlayerSlot(Player player, int slot) { PlayerInventoryWrapper inv = PlayerInventoryWrapper.of(player); return new PlayerItemAccess(inv, inv.getSlot(slot)); }
    static ItemAccess forHandlerIndex(ResourceHandler<ItemResource> handler, int index) { return new HandlerItemAccess(RangedResourceHandler.ofSingleIndex(handler, index), false); }
    static ItemAccess forHandlerIndexStrict(ResourceHandler<ItemResource> handler, int index) { return new HandlerItemAccess(RangedResourceHandler.ofSingleIndex(handler, index), true); }
    static ItemAccess forStack(ItemStack stack) { return new StackItemAccess(stack); }

    /** Limits every operation to one item (for stacked containers that must change one at a time). */
    default ItemAccess oneByOne() { return new OneByOneItemAccess(this); }

    default <T> T getCapability(ItemCapability<T, ItemAccess> capability) {
        ItemResource r = getResource();
        return r.isEmpty() ? null : capability.getCapability(r.toStack(Math.max(1, getAmount())), this);
    }

    ItemResource getResource();
    int getAmount();
    int insert(ItemResource resource, int amount, TransactionContext tx);
    int extract(ItemResource resource, int amount, TransactionContext tx);

    /** Replaces {@code amount} of the current item with {@code newResource}; all or nothing. */
    default int exchange(ItemResource newResource, int amount, TransactionContext tx) {
        ItemResource cur = getResource();
        if (cur.isEmpty() || amount <= 0) return 0;
        try (Transaction t = Transaction.open(tx)) {
            if (extract(cur, amount, t) != amount) return 0;
            if (!newResource.isEmpty() && insert(newResource, amount, t) != amount) return 0;
            t.commit();
            return amount;
        }
    }
}
