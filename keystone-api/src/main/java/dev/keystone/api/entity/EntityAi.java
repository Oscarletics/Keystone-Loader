package dev.keystone.api.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A small set of built-in AI goals. Adapters map these onto the vanilla goal selector.
 * Priority is the vanilla goal priority (lower runs first).
 */
public final class EntityAi {
    /** A single goal entry. */
    public static final class Step {
        private final Kind kind; private final int priority; private final double speed; private final float range;
        private final EntityBehaviour behaviour; private final boolean target;
        Step(Kind kind, int priority, double speed, float range) {
            this(kind, priority, speed, range, null, false);
        }
        Step(Kind kind, int priority, double speed, float range, EntityBehaviour behaviour, boolean target) {
            this.kind = kind; this.priority = priority; this.speed = speed; this.range = range;
            this.behaviour = behaviour; this.target = target;
        }
        /** @return kind */ public Kind kind() { return kind; }
        /** @return priority */ public int priority() { return priority; }
        /** @return speed (wander, panic, melee) */ public double speed() { return speed; }
        /** @return look / target range */ public float range() { return range; }
        /** @return custom behaviour, or {@code null} */ public EntityBehaviour behaviour() { return behaviour; }
        /** @return whether a custom step is a target-selector goal */ public boolean target() { return target; }
    }

    /** Built-in goal kinds, plus {@link #CUSTOM} for {@link EntityBehaviour}. */
    public enum Kind {
        FLOAT, PANIC, WANDER, LOOK_AT_PLAYER, LOOK_AROUND, MELEE_ATTACK, HURT_BY_TARGET, NEAREST_PLAYER_TARGET, CUSTOM
    }

    private final List<Step> steps;
    private EntityAi(List<Step> steps) { this.steps = Collections.unmodifiableList(new ArrayList<Step>(steps)); }
    /** @return steps in registration order */ public List<Step> steps() { return steps; }
    /** @return a peaceful wanderer (float, panic, stroll, look at the player, look around) */
    public static EntityAi peaceful() {
        return builder().floatGoal(0).panic(1, 1.25).wander(2, 1.0).lookAtPlayer(3, 8.0f).lookAround(4).build();
    }
    /** @return builder */ public static Builder builder() { return new Builder(); }

    /** Builder. */
    public static final class Builder {
        private final List<Step> steps = new ArrayList<Step>();
        private Builder() {}
        /** @param priority priority @return this */ public Builder floatGoal(int priority) { steps.add(new Step(Kind.FLOAT, priority, 0, 0)); return this; }
        /** @param priority priority @param speed speed @return this */ public Builder panic(int priority, double speed) { steps.add(new Step(Kind.PANIC, priority, speed, 0)); return this; }
        /** @param priority priority @param speed speed @return this */ public Builder wander(int priority, double speed) { steps.add(new Step(Kind.WANDER, priority, speed, 0)); return this; }
        /** @param priority priority @param range range @return this */ public Builder lookAtPlayer(int priority, float range) { steps.add(new Step(Kind.LOOK_AT_PLAYER, priority, 0, range)); return this; }
        /** @param priority priority @return this */ public Builder lookAround(int priority) { steps.add(new Step(Kind.LOOK_AROUND, priority, 0, 0)); return this; }
        /** @param priority priority @param speed speed @return this */ public Builder meleeAttack(int priority, double speed) { steps.add(new Step(Kind.MELEE_ATTACK, priority, speed, 0)); return this; }
        /** @param priority priority @return this */ public Builder hurtByTarget(int priority) { steps.add(new Step(Kind.HURT_BY_TARGET, priority, 0, 0)); return this; }
        /** @param priority priority @return this */ public Builder nearestPlayerTarget(int priority) { steps.add(new Step(Kind.NEAREST_PLAYER_TARGET, priority, 0, 0)); return this; }
        /**
         * A custom movement / look goal.
         * @param priority priority @param behaviour behaviour @return this
         */
        public Builder custom(int priority, EntityBehaviour behaviour) {
            if (behaviour == null) throw new IllegalArgumentException("behaviour");
            steps.add(new Step(Kind.CUSTOM, priority, 0, 0, behaviour, false)); return this;
        }
        /**
         * A custom target-selector goal.
         * @param priority priority @param behaviour behaviour @return this
         */
        public Builder customTarget(int priority, EntityBehaviour behaviour) {
            if (behaviour == null) throw new IllegalArgumentException("behaviour");
            steps.add(new Step(Kind.CUSTOM, priority, 0, 0, behaviour, true)); return this;
        }
        /** @return an immutable AI set */ public EntityAi build() { return new EntityAi(steps); }
    }
}
