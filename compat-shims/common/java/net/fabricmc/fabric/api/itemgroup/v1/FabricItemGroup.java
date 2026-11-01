package net.fabricmc.fabric.api.itemgroup.v1;

import net.minecraft.world.item.CreativeModeTab;

/** Builder for new creative tabs (register the result in BuiltInRegistries.CREATIVE_MODE_TAB). */
public final class FabricItemGroup {
    private FabricItemGroup() {}
    public static CreativeModeTab.Builder builder() { return CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0); }
}
