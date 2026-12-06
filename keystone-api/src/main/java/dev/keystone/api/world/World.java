package dev.keystone.api.world;

import dev.keystone.api.Identifier;
import dev.keystone.api.block.BlockEntity;
import dev.keystone.api.block.BlockState;
import dev.keystone.api.block.PersistentData;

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
    /**
     * @param sound sound id
     * @param x x
     * @param y y
     * @param z z
     * @param volume volume
     * @param pitch pitch
     */
    default void playSound(Identifier sound, double x, double y, double z, float volume, float pitch) {
        dev.keystone.api.sound.Sound.play(this, x, y, z, sound, volume, pitch);
    }
    /**
     * @param type particle type id
     * @param x x
     * @param y y
     * @param z z
     * @param count count
     */
    default void spawnParticles(Identifier type, double x, double y, double z, int count) {
        dev.keystone.api.particle.Particles.spawn(this, type, x, y, z, count);
    }
    /**
     * Spawns a registered or vanilla entity at a position. Server-side only.
     * @param type type id @param x x @param y y @param z z
     * @return the spawned entity, or {@code null}
     */
    default dev.keystone.api.entity.Entity spawnEntity(Identifier type, double x, double y, double z) {
        return dev.keystone.api.entity.Entities.spawn(this, type, x, y, z);
    }
    /**
     * Persistent data for this dimension, saved in the world's {@code data/keystone.dat}.
     * Use namespaced keys so mods do not collide. Server-side writes are saved with the
     * world and synced to connected clients.
     * @return the data store
     */
    default PersistentData data() { return new PersistentData(); }
    /**
     * @param pos a position
     * @return the biome id there
     */
    default Identifier biomeAt(BlockPos pos) { return dev.keystone.api.spi.KeystoneRuntime.get().biomeAt(this, pos); }
}


