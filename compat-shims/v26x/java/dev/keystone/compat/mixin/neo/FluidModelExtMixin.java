package dev.keystone.compat.mixin.neo;

import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.fluid.FluidTintSource;
import net.neoforged.neoforge.client.fluid.FluidTintSources;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * NeoForge adds {@code FluidModel.fluidTintSource()} (a {@link FluidTintSource}, possibly null). Vanilla only
 * has {@code tintSource()} as a {@link BlockTintSource}. JEI's FluidHelper.getColorTint calls the NeoForge
 * method; without it, rendering a fluid ingredient throws NoSuchMethodError and JEI draws "ERR".
 */
@Mixin(FluidModel.class)
abstract class FluidModelExtMixin {
    @Shadow public abstract BlockTintSource tintSource();

    /** NeoForge record accessor. Wraps the vanilla tint, or falls back to the fluid type's client extension / white. */
    public FluidTintSource fluidTintSource() {
        BlockTintSource t = tintSource();
        if (t instanceof FluidTintSource f) return f;
        if (t != null) return FluidTintSources.of(t);
        return FALLBACK;
    }

    private static final FluidTintSource FALLBACK = new FluidTintSource() {
        @Override public int color(FluidState state) {
            IClientFluidTypeExtensions ext = IClientFluidTypeExtensions.of(state);
            return ext != IClientFluidTypeExtensions.DEFAULT ? ext.getTintColor() : 0xFFFFFFFF;
        }

        @Override public int colorAsStack(FluidStack stack) {
            IClientFluidTypeExtensions ext = IClientFluidTypeExtensions.of(stack.getFluid());
            return ext != IClientFluidTypeExtensions.DEFAULT ? ext.getTintColor(stack) : 0xFFFFFFFF;
        }
    };
}
