package net.neoforged.neoforge.event.entity.living;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.ICancellableEvent;

/** Posted at the start of {@code LivingEntity.knockback}; cancel to prevent it, or change strength and direction. */
public class LivingKnockBackEvent extends LivingEvent implements ICancellableEvent {
    protected float strength; protected double ratioX, ratioZ;
    protected final float originalStrength; protected final double originalRatioX, originalRatioZ;
    public LivingKnockBackEvent(LivingEntity target, float strength, double ratioX, double ratioZ) {
        super(target); this.strength = this.originalStrength = strength; this.ratioX = this.originalRatioX = ratioX; this.ratioZ = this.originalRatioZ = ratioZ;
    }
    public float getStrength() { return strength; }
    public double getRatioX() { return ratioX; }
    public double getRatioZ() { return ratioZ; }
    public float getOriginalStrength() { return originalStrength; }
    public double getOriginalRatioX() { return originalRatioX; }
    public double getOriginalRatioZ() { return originalRatioZ; }
    public void setStrength(float s) { strength = s; }
    public void setRatioX(double x) { ratioX = x; }
    public void setRatioZ(double z) { ratioZ = z; }
}
