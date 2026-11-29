package net.neoforged.neoforge.client.model;

import java.util.List;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A blockstate model whose geometry can depend on the world position (model data, neighboring blocks, …).
 * Official default {@link #collectParts(RandomSource, List)} forwards to the contextual overload
 * with an empty level; {@code ModelBlockRenderer} calls the contextual overload when tessellating.
 */
public interface DynamicBlockStateModel extends BlockStateModel {
    @Override
    default void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
        collectParts(BlockAndTintGetter.EMPTY, BlockPos.ZERO, Blocks.AIR.defaultBlockState(), random, parts);
    }

    void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts);
}
