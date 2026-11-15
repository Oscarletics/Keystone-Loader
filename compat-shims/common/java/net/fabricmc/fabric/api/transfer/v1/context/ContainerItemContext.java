package net.fabricmc.fabric.api.transfer.v1.context;

import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.lookup.v1.item.ItemApiLookup;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/**
 * Where an item that is being asked for an API (e.g. a bucket's fluid storage) lives, so the API can change it.
 * Keystone: item variants are item-only (no components), and overflow goes to the player's inventory or is voided.
 */
public interface ContainerItemContext {
    static ContainerItemContext forPlayerInteraction(Player player, InteractionHand hand) { return player.isCreative() ? forCreativeInteraction(player, player.getItemInHand(hand)) : ofPlayerHand(player, hand); }
    static ContainerItemContext forCreativeInteraction(Player player, ItemStack stack) { return withConstant(stack); }
    static ContainerItemContext ofPlayerHand(Player player, InteractionHand hand) {
        return new Impl(new StackSlot() {
            @Override ItemStack get() { return player.getItemInHand(hand); }
            @Override void set(ItemStack s) { player.setItemInHand(hand, s); }
        }, player);
    }
    static ContainerItemContext ofPlayerCursor(Player player, AbstractContainerMenu menu) {
        return new Impl(new StackSlot() {
            @Override ItemStack get() { return menu.getCarried(); }
            @Override void set(ItemStack s) { menu.setCarried(s); }
        }, player);
    }
    static ContainerItemContext ofPlayerSlot(Player player, SingleSlotStorage<ItemVariant> slot) { return new Impl(slot, player); }
    static ContainerItemContext ofSingleSlot(SingleSlotStorage<ItemVariant> slot) { return new Impl(slot, null); }
    static ContainerItemContext withConstant(ItemStack stack) { return withConstant(ItemVariant.of(stack), stack.getCount()); }
    static ContainerItemContext withConstant(ItemVariant variant, long amount) {
        final ItemStack[] held = {variant.toStack((int) Math.min(Integer.MAX_VALUE, amount))};
        return new Impl(new StackSlot() {
            @Override ItemStack get() { return held[0]; }
            @Override void set(ItemStack s) { held[0] = s; }
        }, null);
    }

    default <A> A find(ItemApiLookup<A, ContainerItemContext> lookup) { return getItemVariant().isBlank() ? null : lookup.find(getItemVariant().toStack((int) Math.max(1, Math.min(64, getAmount()))), this); }
    default ItemVariant getItemVariant() { return getMainSlot().getResource(); }
    default long getAmount() { return getMainSlot().getAmount(); }
    default long insert(ItemVariant item, long maxAmount, TransactionContext tx) {
        long done = getMainSlot().insert(item, maxAmount, tx);
        return done + insertOverflow(item, maxAmount - done, tx);
    }
    default long extract(ItemVariant item, long maxAmount, TransactionContext tx) { return getMainSlot().extract(item, maxAmount, tx); }
    default long exchange(ItemVariant newVariant, long maxAmount, TransactionContext tx) {
        try (net.fabricmc.fabric.api.transfer.v1.transaction.Transaction nested = tx.openNested()) {
            long extracted = extract(getItemVariant(), maxAmount, nested);
            if (insert(newVariant, extracted, nested) == extracted) { nested.commit(); return extracted; }
        }
        return 0;
    }
    SingleSlotStorage<ItemVariant> getMainSlot();
    long insertOverflow(ItemVariant item, long maxAmount, TransactionContext tx);
    List<SingleSlotStorage<ItemVariant>> getAdditionalSlots();

    /** Keystone: a slot backed by an ItemStack getter/setter, restored when its transaction aborts. */
    abstract class StackSlot extends SnapshotParticipant<ItemStack> implements SingleSlotStorage<ItemVariant> {
        abstract ItemStack get();
        abstract void set(ItemStack s);
        @Override protected ItemStack createSnapshot() { return get().copy(); }
        @Override protected void readSnapshot(ItemStack s) { set(s); }
        @Override public ItemVariant getResource() { return ItemVariant.of(get()); }
        @Override public boolean isResourceBlank() { return get().isEmpty(); }
        @Override public long getAmount() { return get().getCount(); }
        @Override public long getCapacity() { return get().isEmpty() ? 64 : get().getMaxStackSize(); }
        @Override public long insert(ItemVariant v, long max, TransactionContext tx) {
            ItemStack s = get();
            if (v.isBlank() || max <= 0 || (!s.isEmpty() && !v.matches(s))) return 0;
            int room = (s.isEmpty() ? v.toStack().getMaxStackSize() : s.getMaxStackSize()) - s.getCount();
            int n = (int) Math.min(room, max);
            if (n <= 0) return 0;
            updateSnapshots(tx);
            set(s.isEmpty() ? v.toStack(n) : copyWithCount(s, s.getCount() + n));
            return n;
        }
        @Override public long extract(ItemVariant v, long max, TransactionContext tx) {
            ItemStack s = get();
            if (s.isEmpty() || !v.matches(s) || max <= 0) return 0;
            int n = (int) Math.min(s.getCount(), max);
            updateSnapshots(tx);
            set(n == s.getCount() ? ItemStack.EMPTY : copyWithCount(s, s.getCount() - n));
            return n;
        }
        private static ItemStack copyWithCount(ItemStack s, int c) { ItemStack r = s.copy(); r.setCount(c); return r; }
    }

    /** Keystone implementation. */
    final class Impl implements ContainerItemContext {
        private final SingleSlotStorage<ItemVariant> main; private final Player player;
        Impl(SingleSlotStorage<ItemVariant> main, Player player) { this.main = main; this.player = player; }
        @Override public SingleSlotStorage<ItemVariant> getMainSlot() { return main; }
        @Override public long insertOverflow(ItemVariant item, long max, TransactionContext tx) {
            // Keystone: overflow goes to the player (inventory, else dropped at their feet) once the outer transaction commits
            if (player != null && max > 0 && !item.isBlank()) {
                final ItemStack give = item.toStack((int) Math.min(Integer.MAX_VALUE, max));
                tx.addOuterCloseCallback(r -> { if (r.wasCommitted()) { if (!player.getInventory().add(give) && !give.isEmpty()) player.level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), give)); } });
            }
            return max;
        }
        @Override public List<SingleSlotStorage<ItemVariant>> getAdditionalSlots() { return Collections.emptyList(); }
    }
}
