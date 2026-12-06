package dev.keystone.api.entity;

import dev.keystone.api.Identifier;
import dev.keystone.api.block.PersistentData;
import dev.keystone.api.world.World;
import java.util.UUID;

/** Any entity. Phase 1 exposes only basics; the entities module grows in later phases. */
public interface Entity {
    /**
     * @return uuid
     */ UUID uuid();
    /**
     * @return current world
     */ World world();
    /**
     * @return x
     */ double x();
    /**
     * @return y
     */ double y();
    /**
     * @return z
     */ double z();
    /**
     * @return this entity's type id, if known
     */
    default Identifier typeId() { return Identifier.of("minecraft", "unknown"); }
    /** Removes this entity from the world. */
    default void discard() {}
    /**
     * Persistent data saved with this entity (including players). Server-side writes are
     * stored in the entity's NBT; the local player's data is also synced to the client.
     * @return the data store
     */
    default PersistentData data() { return new PersistentData(); }
    /** @return yaw in degrees (0 = south / +Z) */ default float yaw() { return 0; }
    /** @return pitch in degrees (negative looks up) */ default float pitch() { return 0; }
    /**
     * Adds to this entity's velocity. No-op if the entity cannot be pushed.
     * @param x x @param y y @param z z
     */
    default void push(double x, double y, double z) {}
}

