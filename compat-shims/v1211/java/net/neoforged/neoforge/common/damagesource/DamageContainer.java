package net.neoforged.neoforge.common.damagesource;

import java.util.EnumMap;
import net.minecraft.world.damagesource.DamageSource;

/**
 * The damage being dealt to an entity, shared by LivingDamageEvent.Pre/Post. Keystone fills the original amount (the
 * value passed to hurt), the amount after armor/enchantments/effects/absorption, and those reductions; reduction
 * modifiers (addModifier) and shield blocking details are not supported.
 */
public class DamageContainer {
    public enum Reduction { ARMOR, ENCHANTMENTS, MOB_EFFECTS, ABSORPTION }
    private final DamageSource source; private final float originalDamage; private float newDamage;
    private final EnumMap<Reduction, Float> reductions = new EnumMap<>(Reduction.class);
    private float blocked, shield; private int invulTicks = 20;
    public DamageContainer(DamageSource source, float originalDamage) { this.source = source; this.originalDamage = this.newDamage = originalDamage; }
    public float getOriginalDamage() { return originalDamage; }
    public DamageSource getSource() { return source; }
    public void setNewDamage(float d) { newDamage = d; }
    public float getNewDamage() { return newDamage; }
    public float getBlockedDamage() { return blocked; }
    public float getShieldDamage() { return shield; }
    public void setPostAttackInvulnerabilityTicks(int t) { invulTicks = t; }
    public int getPostAttackInvulnerabilityTicks() { return invulTicks; }
    public float getReduction(Reduction r) { return reductions.getOrDefault(r, 0f); }
    public void setReduction(Reduction r, float v) { reductions.put(r, v); }
}
