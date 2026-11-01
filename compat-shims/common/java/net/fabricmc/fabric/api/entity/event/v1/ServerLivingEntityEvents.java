package net.fabricmc.fabric.api.entity.event.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** Damage and death of living entities (server). */
public final class ServerLivingEntityEvents {
    private ServerLivingEntityEvents() {}
    public static final Event<AllowDamage> ALLOW_DAMAGE = EventFactory.createArrayBacked(AllowDamage.class, cs -> (e, s, a) -> { for (AllowDamage c : cs) if (!c.allowDamage(e, s, a)) return false; return true; });
    public static final Event<AllowDeath> ALLOW_DEATH = EventFactory.createArrayBacked(AllowDeath.class, cs -> (e, s, a) -> { for (AllowDeath c : cs) if (!c.allowDeath(e, s, a)) return false; return true; });
    public static final Event<AfterDeath> AFTER_DEATH = EventFactory.createArrayBacked(AfterDeath.class, cs -> (e, s) -> { for (AfterDeath c : cs) c.afterDeath(e, s); });
    @FunctionalInterface public interface AllowDamage { boolean allowDamage(LivingEntity entity, DamageSource source, float amount); }
    @FunctionalInterface public interface AllowDeath { boolean allowDeath(LivingEntity entity, DamageSource damageSource, float damageAmount); }
    @FunctionalInterface public interface AfterDeath { void afterDeath(LivingEntity entity, DamageSource damageSource); }
}
