package net.fabricmc.fabric.api.itemgroup.v1;

import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.*;
import java.util.function.Predicate;

/** Editable contents of a creative tab while it is built. */
public class FabricItemGroupEntries implements CreativeModeTab.Output {
    private final CreativeModeTab.ItemDisplayParameters context;
    private final List<ItemStack> displayStacks, searchTabStacks;

    public FabricItemGroupEntries(CreativeModeTab.ItemDisplayParameters context, List<ItemStack> displayStacks, List<ItemStack> searchTabStacks) {
        this.context = context; this.displayStacks = displayStacks; this.searchTabStacks = searchTabStacks;
    }

    public CreativeModeTab.ItemDisplayParameters getContext() { return context; }
    public FeatureFlagSet getEnabledFeatures() { return context.enabledFeatures(); }
    public boolean shouldShowOpRestrictedItems() { return context.hasPermissions(); }
    public List<ItemStack> getDisplayStacks() { return displayStacks; }
    public List<ItemStack> getSearchTabStacks() { return searchTabStacks; }

    @Override public void accept(ItemStack stack, CreativeModeTab.TabVisibility visibility) {
        if (visibility != CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY) displayStacks.add(stack);
        if (visibility != CreativeModeTab.TabVisibility.PARENT_TAB_ONLY) searchTabStacks.add(stack);
    }

    public void prepend(ItemStack stack) { prepend(stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS); }
    public void prepend(ItemLike item) { prepend(new ItemStack(item)); }
    public void prepend(ItemLike item, CreativeModeTab.TabVisibility v) { prepend(new ItemStack(item), v); }
    public void prepend(ItemStack stack, CreativeModeTab.TabVisibility v) {
        if (v != CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY) displayStacks.add(0, stack);
        if (v != CreativeModeTab.TabVisibility.PARENT_TAB_ONLY) searchTabStacks.add(0, stack);
    }

    public void addAfter(ItemLike after, ItemStack... stacks) { addAfter(new ItemStack(after), Arrays.asList(stacks)); }
    public void addAfter(ItemLike after, ItemLike... items) { addAfter(new ItemStack(after), stacks(items)); }
    public void addAfter(ItemStack after, ItemStack... stacks) { addAfter(after, Arrays.asList(stacks)); }
    public void addAfter(ItemStack after, Collection<ItemStack> stacks) { insert(displayStacks, s -> s.getItem() == after.getItem(), stacks, true); insert(searchTabStacks, s -> s.getItem() == after.getItem(), stacks, true); }
    public void addAfter(ItemLike after, Collection<ItemStack> stacks) { addAfter(new ItemStack(after), stacks); }
    public void addBefore(ItemLike before, ItemStack... stacks) { addBefore(new ItemStack(before), Arrays.asList(stacks)); }
    public void addBefore(ItemLike before, ItemLike... items) { addBefore(new ItemStack(before), stacks(items)); }
    public void addBefore(ItemStack before, ItemStack... stacks) { addBefore(before, Arrays.asList(stacks)); }
    public void addBefore(ItemStack before, Collection<ItemStack> stacks) { insert(displayStacks, s -> s.getItem() == before.getItem(), stacks, false); insert(searchTabStacks, s -> s.getItem() == before.getItem(), stacks, false); }
    public void addBefore(ItemLike before, Collection<ItemStack> stacks) { addBefore(new ItemStack(before), stacks); }

    private static List<ItemStack> stacks(ItemLike[] items) { List<ItemStack> r = new ArrayList<ItemStack>(); for (ItemLike i : items) r.add(new ItemStack(i)); return r; }

    private static void insert(List<ItemStack> list, Predicate<ItemStack> anchor, Collection<ItemStack> add, boolean after) {
        for (int i = 0; i < list.size(); i++) if (anchor.test(list.get(i))) { list.addAll(after ? i + 1 : i, add); return; }
        list.addAll(add);
    }
}
