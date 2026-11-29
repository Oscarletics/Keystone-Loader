package dev.keystone.api.world;

import dev.keystone.api.Identifier;
import dev.keystone.api.block.BlockEntity;
import dev.keystone.api.block.BlockState;

/** A loaded dimension. Methods must be called on that world's thread. */
public interface World {
    /**
     * @return dimension id, e.g. {@code minecraft:overworld}
     */
    Identifier dimension();
    /**
     * @return true on the logical client
     */
    boolean isClient();
    /**
     * @param pos position
     * @return the block state there (air if unloaded)
     */
    BlockState getBlock(BlockPos pos);
    /**
     * @param pos position
     * @param state new state
     * @return whether it changed
     */
    boolean setBlock(BlockPos pos, BlockState state);
    /**
     * @param pos position
     * @return whether that chunk is loaded
     */
    boolean isLoaded(BlockPos pos);
    /**
     * @return game time in ticks
     */
    long time();
    /**
     * @return lowest buildable y (0 before 1.18, -64 after in the overworld)
     */
    int minY();
    /**
     * @return one above the highest buildable y
     */
    int maxY();
    /**
     * @param pos position
     * @return the block entity there, or {@code null}
     */
    BlockEntity getBlockEntity(BlockPos pos);
}
