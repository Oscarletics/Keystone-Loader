package net.neoforged.neoforge.capabilities;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.*;
import net.neoforged.neoforge.items.IItemHandler;
public final class Capabilities {
    private Capabilities() {}
    private static ResourceLocation id(String p) { return ResourceLocation.fromNamespaceAndPath("neoforge", p); }
    public static final class ItemHandler {
        public static final BlockCapability<IItemHandler, Direction> BLOCK = BlockCapability.createSided(id("item_handler"), IItemHandler.class);
        public static final EntityCapability<IItemHandler, Void> ENTITY = EntityCapability.createVoid(id("item_handler"), IItemHandler.class);
        public static final EntityCapability<IItemHandler, Direction> ENTITY_AUTOMATION = EntityCapability.createSided(id("item_handler_automation"), IItemHandler.class);
        public static final ItemCapability<IItemHandler, Void> ITEM = ItemCapability.createVoid(id("item_handler"), IItemHandler.class);
        private ItemHandler() {}
    }
    public static final class EnergyStorage {
        public static final BlockCapability<IEnergyStorage, Direction> BLOCK = BlockCapability.createSided(id("energy"), IEnergyStorage.class);
        public static final EntityCapability<IEnergyStorage, Direction> ENTITY = EntityCapability.createSided(id("energy"), IEnergyStorage.class);
        public static final ItemCapability<IEnergyStorage, Void> ITEM = ItemCapability.createVoid(id("energy"), IEnergyStorage.class);
        private EnergyStorage() {}
    }
    public static final class FluidHandler {
        public static final BlockCapability<IFluidHandler, Direction> BLOCK = BlockCapability.createSided(id("fluid_handler"), IFluidHandler.class);
        public static final EntityCapability<IFluidHandler, Direction> ENTITY = EntityCapability.createSided(id("fluid_handler"), IFluidHandler.class);
        public static final ItemCapability<IFluidHandlerItem, Void> ITEM = ItemCapability.createVoid(id("fluid_handler"), IFluidHandlerItem.class);
        private FluidHandler() {}
    }
}
