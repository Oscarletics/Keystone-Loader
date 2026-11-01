package net.neoforged.neoforge.items;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
public class SlotItemHandler extends Slot {
    private static final Container EMPTY = new SimpleContainer(0);
    private final IItemHandler itemHandler; private final int index;
    public SlotItemHandler(IItemHandler h, int index, int x, int y) { super(EMPTY, index, x, y); itemHandler = h; this.index = index; }
    public boolean mayPlace(ItemStack s) { return !s.isEmpty() && itemHandler.isItemValid(index, s); }
    public ItemStack getItem() { return itemHandler.getStackInSlot(index); }
    public void set(ItemStack s) { ((IItemHandlerModifiable) itemHandler).setStackInSlot(index, s); setChanged(); }
    public void initialize(ItemStack s) { ((IItemHandlerModifiable) itemHandler).setStackInSlot(index, s); setChanged(); }
    public void onQuickCraft(ItemStack a, ItemStack b) {}
    public int getMaxStackSize() { return itemHandler.getSlotLimit(index); }
    public int getMaxStackSize(ItemStack s) {
        ItemStack max = s.copyWithCount(s.getMaxStackSize());
        IItemHandler h = itemHandler; ItemStack cur = h.getStackInSlot(index);
        if (h instanceof IItemHandlerModifiable m) {
            m.setStackInSlot(index, ItemStack.EMPTY); ItemStack rem = m.insertItem(index, max, true); m.setStackInSlot(index, cur);
            return max.getCount() - rem.getCount();
        }
        ItemStack rem = h.insertItem(index, max, true);
        return cur.getCount() + max.getCount() - rem.getCount();
    }
    public boolean mayPickup(Player p) { return !itemHandler.extractItem(index, 1, true).isEmpty(); }
    public ItemStack remove(int amount) { return itemHandler.extractItem(index, amount, false); }
    public IItemHandler getItemHandler() { return itemHandler; }
}
