package dev.keystone.api.block;

import dev.keystone.api.Identifier;
import dev.keystone.api.world.BlockPos;
import dev.keystone.api.world.World;

/** A block entity (tile entity) attached to a placed block. */
public interface BlockEntity {
    /**
     * @return the type id, usually the same as the block
     */
    Identifier typeId();
    /**
     * @return position
     */
    BlockPos pos();
    /**
     * @return the world, or {@code null} if not yet placed
     */
    World world();
    /**
     * @return persistent data saved with the chunk
     */
    PersistentData data();
    /**
     * Marks the chunk dirty so the data is saved.
     */
    void setChanged();
}
