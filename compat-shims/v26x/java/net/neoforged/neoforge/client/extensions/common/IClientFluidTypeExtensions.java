package net.neoforged.neoforge.client.extensions.common;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

public interface IClientFluidTypeExtensions {
    IClientFluidTypeExtensions DEFAULT = new IClientFluidTypeExtensions() {};
    Map<FluidType, IClientFluidTypeExtensions> KEYSTONE$BY_TYPE = new ConcurrentHashMap<>();

    static IClientFluidTypeExtensions of(FluidState state) { return of(state.getType()); }
    static IClientFluidTypeExtensions of(Fluid fluid) { return of(dev.keystone.compat.neoforge.FluidTypes.of(fluid)); }
    static IClientFluidTypeExtensions of(FluidType type) { return KEYSTONE$BY_TYPE.getOrDefault(type, DEFAULT); }

    /** Legacy 1.21-style tint/texture hooks. 26.3 prefers {@code FluidModel}/{@code FluidTintSource}; these remain as a fallback for fluids with no registered model. */
    default int getTintColor() { return 0xFFFFFFFF; }
    default int getTintColor(FluidStack stack) { return getTintColor(); }
    default int getTintColor(FluidState state, net.minecraft.client.renderer.block.BlockAndTintGetter getter, BlockPos pos) { return getTintColor(); }
    default Identifier getStillTexture() { return null; }
    default Identifier getFlowingTexture() { return null; }
    default Identifier getOverlayTexture() { return null; }
    default Identifier getStillTexture(FluidStack stack) { return getStillTexture(); }
    default Identifier getFlowingTexture(FluidStack stack) { return getFlowingTexture(); }
    default Identifier getStillTexture(FluidState state, net.minecraft.client.renderer.block.BlockAndTintGetter getter, BlockPos pos) { return getStillTexture(); }
    default Identifier getFlowingTexture(FluidState state, net.minecraft.client.renderer.block.BlockAndTintGetter getter, BlockPos pos) { return getFlowingTexture(); }
    default Identifier getRenderOverlayTexture(net.minecraft.client.Minecraft mc) { return null; }
}
