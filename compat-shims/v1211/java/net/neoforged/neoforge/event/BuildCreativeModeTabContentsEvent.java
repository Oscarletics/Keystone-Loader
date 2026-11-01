package net.neoforged.neoforge.event;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroupEntries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
public class BuildCreativeModeTabContentsEvent extends Event implements IModBusEvent, CreativeModeTab.Output {
    private final CreativeModeTab tab; private final ResourceKey<CreativeModeTab> key; private final FabricItemGroupEntries entries;
    public BuildCreativeModeTabContentsEvent(CreativeModeTab tab, ResourceKey<CreativeModeTab> key, FabricItemGroupEntries entries) { this.tab = tab; this.key = key; this.entries = entries; }
    public CreativeModeTab getTab() { return tab; }
    public ResourceKey<CreativeModeTab> getTabKey() { return key; }
    public FeatureFlagSet getFlags() { return entries.getEnabledFeatures(); }
    public CreativeModeTab.ItemDisplayParameters getParameters() { return entries.getContext(); }
    public boolean hasPermissions() { return entries.shouldShowOpRestrictedItems(); }
    @Override public void accept(ItemStack stack, CreativeModeTab.TabVisibility v) { entries.accept(stack, v); }
    public void insertAfter(ItemStack after, ItemStack stack, CreativeModeTab.TabVisibility v) { entries.addAfter(after, stack); }
    public void insertBefore(ItemStack before, ItemStack stack, CreativeModeTab.TabVisibility v) { entries.addBefore(before, stack); }
    public void insertFirst(ItemStack stack, CreativeModeTab.TabVisibility v) { entries.prepend(stack, v); }
}
