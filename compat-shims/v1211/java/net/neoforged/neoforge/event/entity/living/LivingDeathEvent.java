package net.neoforged.neoforge.event.entity.living;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
/** Fired after death (Keystone cannot cancel it). */
public class LivingDeathEvent extends LivingEvent implements net.neoforged.bus.api.ICancellableEvent {
    private final DamageSource source;
    public LivingDeathEvent(LivingEntity e, DamageSource s) { super(e); source = s; }
    public DamageSource getSource() { return source; }
}
