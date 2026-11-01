package net.fabricmc.fabric.api.transfer.v1.item;

import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/** An item kind (Keystone: the item only; per-stack data is not part of the variant yet). */
public interface ItemVariant extends TransferVariant<Item> {
    static ItemVariant blank() { return Impl.BLANK; }
    static ItemVariant of(ItemLike item) { return item.asItem() == Items.AIR ? Impl.BLANK : new Impl(item.asItem()); }
    static ItemVariant of(ItemStack stack) { return of(stack.getItem()); }
    default Item getItem() { return getObject(); }
    default boolean matches(ItemStack stack) { return stack.getItem() == getObject(); }
    default ItemStack toStack() { return new ItemStack(getObject()); }
    default ItemStack toStack(int count) { return new ItemStack(getObject(), count); }

    /** Keystone implementation. */
    final class Impl implements ItemVariant {
        static final Impl BLANK = new Impl(Items.AIR);
        private final Item item;
        Impl(Item item) { this.item = item; }
        @Override public Item getObject() { return item; }
        @Override public boolean isBlank() { return item == Items.AIR; }
        @Override public boolean equals(Object o) { return o instanceof Impl && ((Impl) o).item == item; }
        @Override public int hashCode() { return item.hashCode(); }
    }
}
