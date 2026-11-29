package dev.keystone.compat.mixin.neo;

import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.FluidModel;
import net.neoforged.neoforge.client.fluid.FluidTintSource;
import net.neoforged.neoforge.client.fluid.FluidTintSources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** NeoForge renames {@code FluidModel.Unbaked.tintSource()} to {@code fluidTintSource()}. */
@Mixin(FluidModel.Unbaked.class)
abstract class FluidModelUnbakedExtMixin {
    @Shadow public abstract BlockTintSource tintSource();

    public FluidTintSource fluidTintSource() {
        BlockTintSource t = tintSource();
        if (t instanceof FluidTintSource f) return f;
        return FluidTintSources.of(t);
    }
}
