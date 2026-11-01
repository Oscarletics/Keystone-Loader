package net.fabricmc.fabric.api.transfer.v1.fluid;

import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/** Fluid storage lookups. */
public final class FluidStorage {
    private FluidStorage() {}
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final BlockApiLookup<Storage<FluidVariant>, Direction> SIDED =
            BlockApiLookup.get(ResourceLocation.tryParse("fabric:sided_fluid_storage"), (Class<Storage<FluidVariant>>) (Class) Storage.class, Direction.class);
}
