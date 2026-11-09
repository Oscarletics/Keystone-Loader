package net.neoforged.neoforge.event.entity.living;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.ICancellableEvent;
/** Posted at the start of hurt (server side); cancel to stop the damage, or change it with setAmount. */
public class LivingIncomingDamageEvent extends LivingEvent implements ICancellableEvent {
    private final DamageSource source; private final float original; private float amount;
    public LivingIncomingDamageEvent(LivingEntity e, DamageSource s, float a) { super(e); source = s; original = a; amount = a; }
    public DamageSource getSource() { return source; }
    public float getAmount() { return amount; }
    public float getOriginalAmount() { return original; }
    public void setAmount(float a) { amount = a; }
}
