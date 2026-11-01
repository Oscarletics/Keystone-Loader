package net.neoforged.neoforge.event.entity.living;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.ICancellableEvent;
/** Cancel to stop the damage. Keystone note: setAmount is not applied yet. */
public class LivingIncomingDamageEvent extends LivingEvent implements ICancellableEvent {
    private final DamageSource source; private float amount;
    public LivingIncomingDamageEvent(LivingEntity e, DamageSource s, float a) { super(e); source = s; amount = a; }
    public DamageSource getSource() { return source; }
    public float getAmount() { return amount; }
    public float getOriginalAmount() { return amount; }
    public void setAmount(float a) { amount = a; }
}
