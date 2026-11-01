package net.neoforged.neoforge.items.wrapper;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
public class RecipeWrapper implements RecipeInput {
    protected final IItemHandlerModifiable inv;
    public RecipeWrapper(IItemHandlerModifiable inv) { this.inv = inv; }
    public ItemStack getItem(int i) { return inv.getStackInSlot(i); }
    public int size() { return inv.getSlots(); }
}
