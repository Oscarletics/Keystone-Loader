package dev.keystone.api.entity;

import dev.keystone.api.Identifier;
import dev.keystone.api.spi.KeystoneRuntime;
import dev.keystone.api.world.World;

/** Lookup and spawn helpers for registered (and vanilla) entity types. */
public final class Entities {
    private Entities() {}

    /**
     * Spawns a registered or vanilla entity at a position on the server. No-op and returns
     * {@code null} on the client or if the type is unknown.
     * @param world world @param type type id @param x x @param y y @param z z
     * @return the spawned entity, or {@code null}
     */
    public static Entity spawn(World world, Identifier type, double x, double y, double z) {
        return KeystoneRuntime.get().spawnEntity(world, type, x, y, z);
    }
}
