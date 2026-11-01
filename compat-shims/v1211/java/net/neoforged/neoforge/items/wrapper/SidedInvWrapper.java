package net.neoforged.neoforge.items.wrapper;

import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
public class SidedInvWrapper implements IItemHandlerModifiable {
    protected final WorldlyContainer inv; protected final Direction side; private final InvWrapper base;
    public SidedInvWrapper(WorldlyContainer inv, Direction side) { this.inv = inv; this.side = side; base = new InvWrapper(inv); }
    private int slot(int i) { int[] s = inv.getSlotsForFace(side); return i < s.length ? s[i] : -1; }
    public int getSlots() { return inv.getSlotsForFace(side).length; }
    public ItemStack getStackInSlot(int i) { int s = slot(i); return s < 0 ? ItemStack.EMPTY : inv.getItem(s); }
    public ItemStack insertItem(int i, ItemStack st, boolean sim) { int s = slot(i); return s < 0 || !inv.canPlaceItemThroughFace(s, st, side) ? st : base.insertItem(s, st, sim); }
    public ItemStack extractItem(int i, int n, boolean sim) { int s = slot(i); return s < 0 || !inv.canTakeItemThroughFace(s, inv.getItem(s), side) ? ItemStack.EMPTY : base.extractItem(s, n, sim); }
    public void setStackInSlot(int i, ItemStack st) { int s = slot(i); if (s >= 0) inv.setItem(s, st); }
    public int getSlotLimit(int i) { return inv.getMaxStackSize(); }
    public boolean isItemValid(int i, ItemStack st) { int s = slot(i); return s >= 0 && inv.canPlaceItem(s, st); }
}
