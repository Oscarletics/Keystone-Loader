package net.neoforged.neoforge.items.wrapper;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/** Presents an item handler as a vanilla RecipeInput. */
public class RecipeWrapper implements RecipeInput {
    protected final IItemHandler inv;
    public RecipeWrapper(IItemHandler inv) { this.inv = inv; }
    /** Older (pre-21.1) signature, kept for mods built against it. */
    public RecipeWrapper(IItemHandlerModifiable inv) { this((IItemHandler) inv); }
    @Override public ItemStack getItem(int i) { return inv.getStackInSlot(i); }
    @Override public int size() { return inv.getSlots(); }
}
