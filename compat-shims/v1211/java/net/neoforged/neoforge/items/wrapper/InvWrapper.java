package net.neoforged.neoforge.items.wrapper;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
public class InvWrapper implements IItemHandlerModifiable {
    private final Container inv;
    public InvWrapper(Container inv) { this.inv = inv; }
    public Container getInv() { return inv; }
    public int getSlots() { return inv.getContainerSize(); }
    public ItemStack getStackInSlot(int s) { return inv.getItem(s); }
    public ItemStack insertItem(int slot, ItemStack stack, boolean sim) {
        if (stack.isEmpty() || !inv.canPlaceItem(slot, stack)) return stack;
        ItemStack ex = inv.getItem(slot);
        int limit = Math.min(stack.getMaxStackSize(), getSlotLimit(slot));
        if (!ex.isEmpty()) { if (!ItemStack.isSameItemSameComponents(stack, ex)) return stack; limit -= ex.getCount(); }
        if (limit <= 0) return stack;
        int n = Math.min(limit, stack.getCount());
        if (!sim) { if (ex.isEmpty()) inv.setItem(slot, stack.copyWithCount(n)); else { ItemStack c = ex.copy(); c.grow(n); inv.setItem(slot, c); } inv.setChanged(); }
        return n == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - n);
    }
    public ItemStack extractItem(int slot, int amount, boolean sim) {
        if (amount == 0) return ItemStack.EMPTY;
        ItemStack ex = inv.getItem(slot);
        if (ex.isEmpty()) return ItemStack.EMPTY;
        int n = Math.min(amount, ex.getCount());
        if (sim) return ex.copyWithCount(n);
        ItemStack r = inv.removeItem(slot, n); inv.setChanged(); return r;
    }
    public void setStackInSlot(int s, ItemStack st) { inv.setItem(s, st); }
    public int getSlotLimit(int s) { return inv.getMaxStackSize(); }
    public boolean isItemValid(int s, ItemStack st) { return inv.canPlaceItem(s, st); }
}
