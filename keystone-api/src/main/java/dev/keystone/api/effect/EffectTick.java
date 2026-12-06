package dev.keystone.api.effect;

import dev.keystone.api.entity.LivingEntity;

/** Called each time a custom effect ticks on an entity. */
@FunctionalInterface
public interface EffectTick {
    /**
     * @param entity the entity
     * @param amplifier 0 = level I
     */
    void onTick(LivingEntity entity, int amplifier);
}
