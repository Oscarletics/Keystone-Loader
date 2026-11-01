package net.minecraftforge.event.entity.living;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Cancelable;
/** Fired with LivingAttackEvent; cancel stops the damage (setAmount is not applied yet). */
@Cancelable
public class LivingHurtEvent extends LivingEvent {
    private final DamageSource source; private float amount;
    public LivingHurtEvent(LivingEntity e, DamageSource s, float a) { super(e); source = s; amount = a; }
    public DamageSource getSource() { return source; }
    public float getAmount() { return amount; }
    public void setAmount(float a) { amount = a; }
}
