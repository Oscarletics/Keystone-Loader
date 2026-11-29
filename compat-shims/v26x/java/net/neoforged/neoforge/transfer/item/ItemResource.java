package net.neoforged.neoforge.transfer.item;

import com.mojang.serialization.Codec;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.transfer.resource.DataComponentHolderResource;

/** An item with its data components and no count (immutable). Keystone's implementation of NeoForge's transfer API. */
public final class ItemResource implements DataComponentHolderResource<Item> {
    public static final ItemResource EMPTY = new ItemResource(ItemStack.EMPTY);
    public static final Codec<ItemResource> CODEC = ItemStack.CODEC.xmap(ItemResource::of, ItemResource::toStack);
    public static final Codec<ItemResource> OPTIONAL_CODEC = ItemStack.OPTIONAL_CODEC.xmap(ItemResource::of, ItemResource::toStack);
    public static final StreamCodec<RegistryFriendlyByteBuf, ItemResource> STREAM_CODEC = ItemStack.OPTIONAL_STREAM_CODEC.map(ItemResource::of, ItemResource::toStack);

    private final ItemStack stack; // count 1, never handed out

    private ItemResource(ItemStack stack) { this.stack = stack; }

    public static ItemResource of(ItemStack s) { return s.isEmpty() ? EMPTY : new ItemResource(s.copyWithCount(1)); }
    public static ItemResource of(ItemStackTemplate t) { return of(t.create()); }
    public static ItemResource of(ItemLike i) { return of(new ItemStack(i)); }
    public static ItemResource of(ItemLike i, DataComponentPatch patch) { return of(new ItemStack(i.asItem().builtInRegistryHolder(), 1, patch)); }
    public static ItemResource of(Holder<Item> h) { return of(new ItemStack(h)); }
    public static ItemResource of(Holder<Item> h, DataComponentPatch patch) { return of(new ItemStack(h, 1, patch)); }

    @Override public Item value() { return stack.getItem(); }
    public Item getItem() { return stack.getItem(); }
    @Override public Holder<Item> typeHolder() { return stack.typeHolder(); }
    @Override public boolean isEmpty() { return stack.isEmpty(); }
    public boolean matches(ItemStack s) { return isEmpty() ? s.isEmpty() : ItemStack.isSameItemSameComponents(stack, s); }
    public boolean matches(ItemStackTemplate t) { return matches(t.create()); }
    public boolean is(ItemLike i) { return getItem() == i.asItem(); }
    public boolean test(Predicate<ItemStack> p) { return p.test(stack.copy()); }
    @Override public boolean isComponentsPatchEmpty() { return stack.getComponentsPatch().isEmpty(); }
    @Override public ItemResource withMergedPatch(DataComponentPatch patch) { if (isEmpty()) return this; ItemStack c = stack.copy(); c.applyComponents(patch); return new ItemResource(c); }
    @Override public <D> ItemResource with(DataComponentType<D> type, D value) { if (isEmpty()) return this; ItemStack c = stack.copy(); c.set(type, value); return new ItemResource(c); }
    @Override public <D> ItemResource with(Supplier<? extends DataComponentType<D>> type, D value) { return with(type.get(), value); }
    @Override public ItemResource without(DataComponentType<?> type) { if (isEmpty()) return this; ItemStack c = stack.copy(); c.remove(type); return new ItemResource(c); }
    @Override public ItemResource without(Supplier<? extends DataComponentType<?>> type) { return without(type.get()); }
    @Override public DataComponentMap getComponents() { return stack.getComponents(); }
    @Override public DataComponentPatch getComponentsPatch() { return stack.getComponentsPatch(); }
    public ItemStack toStack(int count) { return count <= 0 || isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(count); }
    public ItemStack toStack() { return toStack(1); }
    public int getMaxStackSize() { return stack.getMaxStackSize(); }
    public Component getHoverName() { return stack.getHoverName(); }
    @Override public boolean equals(Object o) { return o == this || o instanceof ItemResource r && (isEmpty() ? r.isEmpty() : !r.isEmpty() && ItemStack.isSameItemSameComponents(stack, r.stack)); }
    @Override public int hashCode() { return isEmpty() ? 0 : ItemStack.hashItemAndComponents(stack); }
    @Override public String toString() { return isEmpty() ? "ItemResource[EMPTY]" : "ItemResource[" + typeHolder().getRegisteredName() + (isComponentsPatchEmpty() ? "" : " " + getComponentsPatch()) + "]"; }
}
