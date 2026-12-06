package dev.keystone.api.client.render;

import dev.keystone.api.block.BlockState;
import dev.keystone.api.world.BlockPos;

/** Colours a block model's tinted faces; see {@link Rendering#blockTint}. */
public interface BlockTint {
    /** @param state the block state @param pos where (null when drawn as an item or particle) @return colour 0xRRGGBB */ int color(BlockState state, BlockPos pos);
}
