package net.neoforged.neoforge.transfer.item;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.transaction.RootCommitJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** A player's inventory (36 main slots, 4 armour, offhand) as an item resource handler. */
public final class PlayerInventoryWrapper extends VanillaContainerWrapper {
    private static final Map<Inventory, PlayerInventoryWrapper> CACHE = new WeakHashMap<>();
    private static final int MAIN = 36;
    private final Inventory inventory;

    private PlayerInventoryWrapper(Inventory inventory) { super(inventory); this.inventory = inventory; }

    public static PlayerInventoryWrapper of(Player player) { return of(player.getInventory()); }
    public static PlayerInventoryWrapper of(Inventory inventory) { synchronized (CACHE) { return CACHE.computeIfAbsent(inventory, PlayerInventoryWrapper::new); } }

    public ResourceHandler<ItemResource> getSlot(int index) { return RangedResourceHandler.ofSingleIndex(this, index); }
    public ResourceHandler<ItemResource> getMainHandSlot() { return getSlot(inventory.getSelectedSlot()); }
    public ResourceHandler<ItemResource> getHandSlot(InteractionHand hand) { return hand == InteractionHand.MAIN_HAND ? getMainHandSlot() : getSlot(Inventory.SLOT_OFFHAND); }
    public ResourceHandler<ItemResource> getHandSlots() { return new CombinedResourceHandler<>(getMainHandSlot(), getSlot(Inventory.SLOT_OFFHAND)); }
    public ResourceHandler<ItemResource> getMainSlots() { return RangedResourceHandler.of(this, 0, MAIN); }
    public ResourceHandler<ItemResource> getArmorSlot(EquipmentSlot slot) {
        if (slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) throw new IllegalArgumentException("Not an armour slot: " + slot);
        return getSlot(MAIN + slot.getIndex());
    }
    public ResourceHandler<ItemResource> getArmorSlots() { return RangedResourceHandler.of(this, MAIN, MAIN + 4); }

    /** Inserts into the main inventory like picking items up: matching stacks first (selected slot, offhand), then empty slots. */
    @Override public int insert(ItemResource r, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(r, amount);
        int done = 0;
        int sel = inventory.getSelectedSlot();
        if (r.matches(inventory.getItem(sel))) done += insert(sel, r, amount, tx);
        if (done < amount && r.matches(inventory.getItem(Inventory.SLOT_OFFHAND))) done += insert(Inventory.SLOT_OFFHAND, r, amount - done, tx);
        if (done < amount) done += ResourceHandlerUtil.insertStacking(getMainSlots(), r, amount - done, tx);
        return done;
    }

    /** Inserts what fits and drops the rest at the player's feet (after the outermost transaction commits). */
    public void placeItemBackInInventory(ItemResource r, int amount, TransactionContext tx) {
        int in = insert(r, amount, tx);
        if (in < amount) drop(r, amount - in, false, true, tx);
    }

    public void drop(ItemResource r, int amount, boolean throwRandomly, boolean retainOwnership, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(r, amount);
        if (amount == 0) return;
        Player player = inventory.player;
        new RootCommitJournal(() -> {
            int left = amount;
            while (left > 0) {
                int n = Math.min(left, Math.max(1, r.getMaxStackSize()));
                ItemStack s = r.toStack(n);
                player.drop(s, throwRandomly, retainOwnership ? net.minecraft.util.Prediction.SERVER_ONLY : net.minecraft.util.Prediction.PREDICTED);
                left -= n;
            }
        }).updateSnapshots(tx);
    }

    @Override public String toString() { return "PlayerInventoryWrapper[" + inventory.player.getName().getString() + "]"; }
}
