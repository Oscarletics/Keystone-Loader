package dev.keystone.adapter.v1211;

import dev.keystone.api.entity.EntityBehaviour;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

/** A vanilla goal that delegates to a Keystone {@link EntityBehaviour}. */
final class KeystoneBehaviourGoal extends Goal {
    private final Mob mob;
    private final EntityBehaviour behaviour;

    KeystoneBehaviourGoal(Mob mob, EntityBehaviour behaviour) {
        this.mob = mob;
        this.behaviour = behaviour;
    }

    private dev.keystone.api.entity.Entity wrap() {
        return mob instanceof net.minecraft.world.entity.LivingEntity le ? new Wrappers.LivingW(le) : new Entities1211.EntityW(mob);
    }

    @Override public boolean canUse() { return behaviour.canStart(wrap()); }
    @Override public boolean canContinueToUse() { return behaviour.canContinue(wrap()); }
    @Override public void start() { behaviour.start(wrap()); }
    @Override public void stop() { behaviour.stop(wrap()); }
    @Override public void tick() { behaviour.tick(wrap()); }
}
