package net.neoforged.neoforge.items;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.INBTSerializable;
public class ItemStackHandler implements IItemHandlerModifiable, INBTSerializable<CompoundTag> {
    protected NonNullList<ItemStack> stacks;
    public ItemStackHandler() { this(1); }
    public ItemStackHandler(int size) { stacks = NonNullList.withSize(size, ItemStack.EMPTY); }
    public ItemStackHandler(NonNullList<ItemStack> s) { stacks = s; }
    public void setSize(int size) { stacks = NonNullList.withSize(size, ItemStack.EMPTY); }
    public void setStackInSlot(int slot, ItemStack s) { validateSlotIndex(slot); stacks.set(slot, s); onContentsChanged(slot); }
    public int getSlots() { return stacks.size(); }
    public ItemStack getStackInSlot(int slot) { validateSlotIndex(slot); return stacks.get(slot); }
    public ItemStack insertItem(int slot, ItemStack stack, boolean sim) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        if (!isItemValid(slot, stack)) return stack;
        validateSlotIndex(slot);
        ItemStack ex = stacks.get(slot);
        int limit = getStackLimit(slot, stack);
        if (!ex.isEmpty()) { if (!ItemStack.isSameItemSameComponents(stack, ex)) return stack; limit -= ex.getCount(); }
        if (limit <= 0) return stack;
        boolean reach = stack.getCount() > limit;
        if (!sim) { if (ex.isEmpty()) stacks.set(slot, reach ? stack.copyWithCount(limit) : stack); else ex.grow(reach ? limit : stack.getCount()); onContentsChanged(slot); }
        return reach ? stack.copyWithCount(stack.getCount() - limit) : ItemStack.EMPTY;
    }
    public ItemStack extractItem(int slot, int amount, boolean sim) {
        if (amount == 0) return ItemStack.EMPTY;
        validateSlotIndex(slot);
        ItemStack ex = stacks.get(slot);
        if (ex.isEmpty()) return ItemStack.EMPTY;
        int toExtract = Math.min(amount, ex.getMaxStackSize());
        if (ex.getCount() <= toExtract) { if (!sim) { stacks.set(slot, ItemStack.EMPTY); onContentsChanged(slot); return ex; } return ex.copy(); }
        if (!sim) { stacks.set(slot, ex.copyWithCount(ex.getCount() - toExtract)); onContentsChanged(slot); }
        return ex.copyWithCount(toExtract);
    }
    public int getSlotLimit(int slot) { return Item_MAX; }
    private static final int Item_MAX = 99;
    protected int getStackLimit(int slot, ItemStack s) { return Math.min(getSlotLimit(slot), s.getMaxStackSize()); }
    public boolean isItemValid(int slot, ItemStack s) { return true; }
    public CompoundTag serializeNBT(HolderLookup.Provider p) {
        ListTag l = new ListTag();
        for (int i = 0; i < stacks.size(); i++) if (!stacks.get(i).isEmpty()) { CompoundTag t = new CompoundTag(); t.putInt("Slot", i); l.add(stacks.get(i).save(p, t)); }
        CompoundTag n = new CompoundTag(); n.put("Items", l); n.putInt("Size", stacks.size()); return n;
    }
    public void deserializeNBT(HolderLookup.Provider p, CompoundTag n) {
        setSize(n.contains("Size", Tag.TAG_INT) ? n.getInt("Size") : stacks.size());
        ListTag l = n.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < l.size(); i++) { CompoundTag t = l.getCompound(i); int s = t.getInt("Slot"); if (s >= 0 && s < stacks.size()) ItemStack.parse(p, t).ifPresent(st -> stacks.set(s, st)); }
        onLoad();
    }
    protected void validateSlotIndex(int slot) { if (slot < 0 || slot >= stacks.size()) throw new RuntimeException("Slot " + slot + " not in valid range - [0," + stacks.size() + ")"); }
    protected void onLoad() {}
    protected void onContentsChanged(int slot) {}
}
