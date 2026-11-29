package net.neoforged.neoforge.capabilities;

import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;

/** NeoForge 26.x's built-in capabilities, on the transfer API (ResourceHandler / EnergyHandler). */
public final class Capabilities {
    private Capabilities() {}
    private static Identifier id(String p) { return Identifier.fromNamespaceAndPath("neoforge", p); }
    @SuppressWarnings({"unchecked", "rawtypes"}) private static <T> Class<T> c(Class<?> k) { return (Class) k; }
    public static final class Item {
        public static final BlockCapability<ResourceHandler<ItemResource>, Direction> BLOCK = BlockCapability.createSided(id("item_handler"), c(ResourceHandler.class));
        public static final EntityCapability<ResourceHandler<ItemResource>, Void> ENTITY = EntityCapability.createVoid(id("item_handler"), c(ResourceHandler.class));
        public static final EntityCapability<ResourceHandler<ItemResource>, Direction> ENTITY_AUTOMATION = EntityCapability.createSided(id("item_handler_automation"), c(ResourceHandler.class));
        public static final ItemCapability<ResourceHandler<ItemResource>, ItemAccess> ITEM = ItemCapability.create(id("item_handler"), c(ResourceHandler.class), ItemAccess.class);
        private Item() {}
    }
    public static final class Energy {
        public static final BlockCapability<EnergyHandler, Direction> BLOCK = BlockCapability.createSided(id("energy_handler"), EnergyHandler.class);
        public static final EntityCapability<EnergyHandler, Direction> ENTITY = EntityCapability.createSided(id("energy_handler"), EnergyHandler.class);
        public static final ItemCapability<EnergyHandler, ItemAccess> ITEM = ItemCapability.create(id("energy_handler"), EnergyHandler.class, ItemAccess.class);
        private Energy() {}
    }
    public static final class Fluid {
        public static final BlockCapability<ResourceHandler<FluidResource>, Direction> BLOCK = BlockCapability.createSided(id("fluid_handler"), c(ResourceHandler.class));
        public static final EntityCapability<ResourceHandler<FluidResource>, Direction> ENTITY = EntityCapability.createSided(id("fluid_handler"), c(ResourceHandler.class));
        public static final ItemCapability<ResourceHandler<FluidResource>, ItemAccess> ITEM = ItemCapability.create(id("fluid_handler"), c(ResourceHandler.class), ItemAccess.class);
        private Fluid() {}
    }
}
