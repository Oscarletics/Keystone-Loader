package net.neoforged.neoforge.client.extensions.common;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Client fluid rendering info. Keystone has no FluidType registry, so {@link #of} answers for vanilla
 * water and lava and falls back to water textures (untinted) for anything else.
 */
public interface IClientFluidTypeExtensions {
    IClientFluidTypeExtensions DEFAULT = new IClientFluidTypeExtensions() {};

    static IClientFluidTypeExtensions of(Fluid f) {
        if (f.isSame(Fluids.LAVA)) return Vanilla.LAVA;
        if (f.isSame(Fluids.WATER)) return Vanilla.WATER;
        return DEFAULT;
    }
    static IClientFluidTypeExtensions of(FluidState s) { return of(s.getType()); }

    default int getTintColor() { return 0xFFFFFFFF; }
    default ResourceLocation getStillTexture() { return ResourceLocation.withDefaultNamespace("block/water_still"); }
    default ResourceLocation getFlowingTexture() { return ResourceLocation.withDefaultNamespace("block/water_flow"); }
    default ResourceLocation getOverlayTexture() { return null; }
    default ResourceLocation getRenderOverlayTexture(net.minecraft.client.Minecraft mc) { return null; }
    default int getTintColor(FluidStack stack) { return getTintColor(); }
    default ResourceLocation getStillTexture(FluidStack stack) { return getStillTexture(); }
    default ResourceLocation getFlowingTexture(FluidStack stack) { return getFlowingTexture(); }
    default int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) { return getTintColor(); }
    default ResourceLocation getStillTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) { return getStillTexture(); }
    default ResourceLocation getFlowingTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) { return getFlowingTexture(); }

    final class Vanilla {
        private Vanilla() {}
        static final IClientFluidTypeExtensions WATER = new IClientFluidTypeExtensions() {
            public int getTintColor() { return 0xFF3F76E4; }
        };
        static final IClientFluidTypeExtensions LAVA = new IClientFluidTypeExtensions() {
            public ResourceLocation getStillTexture() { return ResourceLocation.withDefaultNamespace("block/lava_still"); }
            public ResourceLocation getFlowingTexture() { return ResourceLocation.withDefaultNamespace("block/lava_flow"); }
        };
    }
}
