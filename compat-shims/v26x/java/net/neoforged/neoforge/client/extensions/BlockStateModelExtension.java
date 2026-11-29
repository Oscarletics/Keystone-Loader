package net.neoforged.neoforge.client.extensions;

import java.util.List;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** Official 26.x extension on {@link BlockStateModel}: contextual collectParts / particle / flags. */
public interface BlockStateModelExtension {
    private BlockStateModel self() {
        return (BlockStateModel) this;
    }

    default Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        return null;
    }

    default void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
        self().collectParts(random, parts);
    }

    default Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        return self().particleMaterial();
    }

    default int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        return self().materialFlags();
    }

    default boolean hasMaterialFlag(BlockAndTintGetter level, BlockPos pos, BlockState state, int flag) {
        return (materialFlags(level, pos, state) & flag) != 0;
    }
}
