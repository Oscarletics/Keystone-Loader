package dev.keystone.api.entity;

import dev.keystone.api.Identifier;

/** Why an entity was hurt or died. */
public interface DamageSource {
    /**
     * @return damage type id, e.g. {@code minecraft:generic} or {@code minecraft:player}
     */
    Identifier type();
    /**
     * @return the attacking entity, or {@code null}
     */
    Entity attacker();
}
