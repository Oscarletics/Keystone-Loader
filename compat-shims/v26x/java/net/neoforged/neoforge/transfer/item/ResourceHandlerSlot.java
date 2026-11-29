package net.neoforged.neoforge.transfer.item;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.IndexModifier;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.world.inventory.StackCopySlot;

/** A menu slot showing one index of an item resource handler. */
public class ResourceHandlerSlot extends StackCopySlot {
    private final ResourceHandler<ItemResource> handler;
    private final IndexModifier<ItemResource> modifier;
    private final int index;
    public ResourceHandlerSlot(ResourceHandler<ItemResource> handler, IndexModifier<ItemResource> modifier, int index, int x, int y) {
        super(index, x, y); this.handler = handler; this.modifier = modifier; this.index = index;
    }
    @Override public boolean mayPlace(ItemStack s) { return !s.isEmpty() && handler.isValid(index, ItemResource.of(s)); }
    @Override protected ItemStack getStackCopy() { return ItemUtil.getStack(handler, index); }
    @Override protected void setStackCopy(ItemStack s) { modifier.set(index, ItemResource.of(s), s.getCount()); }
    @Override public void onQuickCraft(ItemStack a, ItemStack b) {}
    @Override public int getMaxStackSize() { return handler.getCapacityAsInt(index, ItemResource.EMPTY); }
    @Override public int getMaxStackSize(ItemStack s) { return handler.getCapacityAsInt(index, ItemResource.of(s)); }
    @Override public boolean mayPickup(Player p) { return true; }
    public ResourceHandler<ItemResource> getResourceHandler() { return handler; }
    public boolean isSameInventory(Slot other) { return other instanceof ResourceHandlerSlot r && r.handler == handler; }
}
