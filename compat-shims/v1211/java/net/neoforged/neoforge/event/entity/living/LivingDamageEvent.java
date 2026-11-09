package net.neoforged.neoforge.event.entity.living;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.damagesource.DamageContainer;

/** Pre: posted in actuallyHurt after armor, enchantment, effect and absorption reductions (change the damage with setNewDamage). Post: after health is reduced. */
public abstract class LivingDamageEvent extends LivingEvent {
    private LivingDamageEvent(LivingEntity e) { super(e); }

    public static class Pre extends LivingDamageEvent {
        private final DamageContainer container;
        public Pre(LivingEntity entity, DamageContainer container) { super(entity); this.container = container; }
        public DamageContainer getContainer() { return container; }
        public DamageSource getSource() { return container.getSource(); }
        public float getNewDamage() { return container.getNewDamage(); }
        public float getOriginalDamage() { return container.getOriginalDamage(); }
        public void setNewDamage(float d) { container.setNewDamage(d); }
    }

    public static class Post extends LivingDamageEvent {
        private final DamageContainer container;
        public Post(LivingEntity entity, DamageContainer container) { super(entity); this.container = container; }
        public float getOriginalDamage() { return container.getOriginalDamage(); }
        public DamageSource getSource() { return container.getSource(); }
        public float getNewDamage() { return container.getNewDamage(); }
        public float getBlockedDamage() { return container.getBlockedDamage(); }
        public float getShieldDamage() { return container.getShieldDamage(); }
        public int getPostAttackInvulnerabilityTicks() { return container.getPostAttackInvulnerabilityTicks(); }
        public float getReduction(DamageContainer.Reduction r) { return container.getReduction(r); }
    }
}
