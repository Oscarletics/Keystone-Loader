package net.neoforged.neoforge.world.inventory;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** A menu slot whose contents are a copy read from / written back to something that is not a vanilla Container. */
public abstract class StackCopySlot extends Slot {
    private static final SimpleContainer NONE = new SimpleContainer(0);
    private ItemStack cached;
    public StackCopySlot(int index, int x, int y) { super(NONE, index, x, y); }
    protected abstract ItemStack getStackCopy();
    protected abstract void setStackCopy(ItemStack stack);
    @Override public final ItemStack getItem() { if (cached == null) cached = getStackCopy(); return cached; }
    @Override public final void set(ItemStack stack) { setStackCopy(stack); clearCachedReturnStack(); }
    @Override public final void setChanged() { if (cached != null) setStackCopy(cached); clearCachedReturnStack(); }
    @Override public ItemStack remove(int amount) {
        ItemStack s = getStackCopy().copy();
        ItemStack out = s.split(amount);
        setStackCopy(s);
        clearCachedReturnStack();
        return out;
    }
    protected void clearCachedReturnStack() { cached = null; }
}
