package dev.keystone.api.entity;

/**
 * A custom AI goal. Adapters run this through the vanilla goal selector so it can sit
 * alongside the built-in steps ({@link EntityAi}).
 */
public interface EntityBehaviour {
    /**
     * @param entity the mob
     * @return whether this goal may start
     */
    default boolean canStart(Entity entity) { return true; }
    /**
     * @param entity the mob
     * @return whether an already-running goal should keep running
     */
    default boolean canContinue(Entity entity) { return canStart(entity); }
    /** @param entity the mob */ default void start(Entity entity) {}
    /** @param entity the mob */ default void stop(Entity entity) {}
    /** @param entity the mob */ default void tick(Entity entity) {}
}

