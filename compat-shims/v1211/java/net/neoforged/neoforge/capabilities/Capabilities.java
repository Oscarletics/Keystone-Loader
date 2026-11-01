package net.neoforged.neoforge.capabilities;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.items.IItemHandler;
public final class Capabilities {
    private Capabilities() {}
    public static final class ItemHandler {
        public static final BlockCapability<IItemHandler, Direction> BLOCK = BlockCapability.createSided(ResourceLocation.fromNamespaceAndPath("neoforge", "item_handler"), IItemHandler.class);
        private ItemHandler() {}
    }
}
