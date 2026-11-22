package net.neoforged.neoforge.client.extensions.common;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.FluidType;

public interface IClientFluidTypeExtensions {
    IClientFluidTypeExtensions DEFAULT = new IClientFluidTypeExtensions() {};
    Map<FluidType, IClientFluidTypeExtensions> KEYSTONE$BY_TYPE = new ConcurrentHashMap<>();

    static IClientFluidTypeExtensions of(FluidState state) { return of(state.getType()); }
    static IClientFluidTypeExtensions of(Fluid fluid) { return of(dev.keystone.compat.neoforge.FluidTypes.of(fluid)); }
    static IClientFluidTypeExtensions of(FluidType type) { return KEYSTONE$BY_TYPE.getOrDefault(type, DEFAULT); }
}
