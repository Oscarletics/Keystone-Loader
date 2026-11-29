package net.neoforged.neoforge.transfer.item;

import java.util.Optional;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.transfer.ItemAccessResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;

/** Items stored in an {@link ItemContainerContents} component of the accessed item (shulker-box style). */
public class ItemAccessItemHandler extends ItemAccessResourceHandler<ItemResource> {
    protected final Item validItem;
    protected final DataComponentType<ItemContainerContents> component;
    public ItemAccessItemHandler(ItemAccess access, DataComponentType<ItemContainerContents> component, int size) {
        super(access, size); this.component = component; this.validItem = access.getResource().getItem();
    }
    protected ItemContainerContents getContents(ItemResource r) { return r.getOrDefault(component, ItemContainerContents.EMPTY); }
    protected Optional<ItemStackTemplate> getTemplateFromContents(ItemContainerContents contents, int index) {
        NonNullList<ItemStack> l = NonNullList.withSize(Math.max(size, contentsSize(contents)), ItemStack.EMPTY);
        contents.copyInto(l);
        ItemStack s = index < l.size() ? l.get(index) : ItemStack.EMPTY;
        return s.isEmpty() ? Optional.empty() : Optional.of(ItemStackTemplate.fromNonEmptyStack(s));
    }
    @Override protected ItemResource getResourceFrom(ItemResource acc, int index) { return getTemplateFromContents(getContents(acc), index).map(ItemResource::of).orElse(ItemResource.EMPTY); }
    @Override protected int getAmountFrom(ItemResource acc, int index) { return getTemplateFromContents(getContents(acc), index).map(ItemStackTemplate::count).orElse(0); }
    @Override protected ItemResource update(ItemResource acc, int index, ItemResource r, int amount) {
        if (!acc.is(validItem)) return null;
        NonNullList<ItemStack> l = NonNullList.withSize(size, ItemStack.EMPTY);
        getContents(acc).copyInto(l);
        l.set(index, r.toStack(amount));
        return acc.with(component, ItemContainerContents.fromItems(l));
    }
    @Override public boolean isValid(int index, ItemResource r) { return r.getItem().canFitInsideContainerItems(); }
    @Override protected int getCapacity(int index, ItemResource r) { return r.isEmpty() ? Item.ABSOLUTE_MAX_STACK_SIZE : r.getMaxStackSize(); }

    /** {@code ItemContainerContents.size()} exists only on 26.3; fall back to the mixin {@code getSlots()} or the copy length. */
    private static int contentsSize(ItemContainerContents contents) {
        try {
            return (int) ItemContainerContents.class.getMethod("size").invoke(contents);
        } catch (ReflectiveOperationException ignored) {}
        try {
            return (int) contents.getClass().getMethod("getSlots").invoke(contents);
        } catch (ReflectiveOperationException ignored) {}
        return 0;
    }
}
