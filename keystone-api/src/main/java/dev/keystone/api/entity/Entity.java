package dev.keystone.api.entity;

import dev.keystone.api.Identifier;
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
}

