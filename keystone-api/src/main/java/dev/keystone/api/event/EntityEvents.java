package dev.keystone.api.event;

import dev.keystone.api.Identifier;
import dev.keystone.api.entity.Entity;
import dev.keystone.api.world.World;

/** Entity lifecycle events. @since 0.1.0 */
public final class EntityEvents {
    private EntityEvents() {}
    /** An entity (vanilla, custom, or projectile) was added to a server world (summon, natural spawn, throw). */
    public static final EventKey<Spawn> SPAWN = EventKey.of(Identifier.of("keystone", "entity/spawn"), Spawn.class);

    /** Entity spawn. */
    public interface Spawn extends Event {
        /** @return the world */ World world();
        /** @return the entity */ Entity entity();
    }
}
