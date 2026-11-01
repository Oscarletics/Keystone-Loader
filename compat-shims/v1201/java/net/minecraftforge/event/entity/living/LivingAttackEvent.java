package net.minecraftforge.event.entity.living;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Cancelable;
/** Cancel to stop the damage. */
@Cancelable
public class LivingAttackEvent extends LivingEvent {
    private final DamageSource source; private float amount;
    public LivingAttackEvent(LivingEntity e, DamageSource s, float a) { super(e); source = s; amount = a; }
    public DamageSource getSource() { return source; }
    public float getAmount() { return amount; }
    public void setAmount(float a) { amount = a; }
}
