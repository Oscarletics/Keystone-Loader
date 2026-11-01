package net.minecraftforge.event.entity.living;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Cancelable;
/** Keystone fires this after death; canceling cannot undo it. */
@Cancelable
public class LivingDeathEvent extends LivingEvent {
    private final DamageSource source;
    public LivingDeathEvent(LivingEntity e, DamageSource s) { super(e); source = s; }
    public DamageSource getSource() { return source; }
}
