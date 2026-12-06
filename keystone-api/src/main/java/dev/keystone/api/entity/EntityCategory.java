package dev.keystone.api.entity;

/** Vanilla mob category used for spawning caps and natural spawn lists. */
public enum EntityCategory {
    /** Peaceful land animals. */
    CREATURE,
    /** Hostile mobs. */
    MONSTER,
    /** Ambient (e.g. bats). */
    AMBIENT,
    /** Water ambient (fish). */
    WATER_AMBIENT,
    /** Water creatures (squid, dolphins). */
    WATER_CREATURE,
    /** Not naturally spawned (projectiles, markers). */
    MISC
}
