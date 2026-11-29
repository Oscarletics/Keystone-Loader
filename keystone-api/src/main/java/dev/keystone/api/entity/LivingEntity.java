package dev.keystone.api.entity;

import dev.keystone.api.Identifier;

/** A living entity (players, mobs). */
public interface LivingEntity extends Entity {
    /**
     * @return current health
     */
    default float health() { throw new UnsupportedOperationException("health is not available in this context"); }
    /**
     * @return max health
     */
    default float maxHealth() { throw new UnsupportedOperationException("maxHealth is not available in this context"); }
    /**
     * @param effect effect id
     * @param durationTicks duration
     * @param amplifier 0 = level I
     */
    default void addEffect(Identifier effect, int durationTicks, int amplifier) {
        throw new UnsupportedOperationException("addEffect is not available in this context");
    }
    /**
     * @param effect effect id
     * @return whether the effect is active
     */
    default boolean hasEffect(Identifier effect) { return false; }
}
