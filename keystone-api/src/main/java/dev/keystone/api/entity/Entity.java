package dev.keystone.api.entity;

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
}
