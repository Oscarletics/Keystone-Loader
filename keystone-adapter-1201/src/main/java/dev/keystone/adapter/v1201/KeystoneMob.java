package dev.keystone.adapter.v1201;

import dev.keystone.api.entity.EntityAi;
import dev.keystone.api.entity.EntityDefinition;
import dev.keystone.api.event.EntityEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** A Keystone-registered mob. Public so {@code EntityType} can construct it. */
public class KeystoneMob extends PathfinderMob {
    final EntityDefinition definition;
    final dev.keystone.api.Identifier keystoneId;
    private boolean spawnPosted;

    public KeystoneMob(EntityType<? extends KeystoneMob> type, Level level, EntityDefinition definition, dev.keystone.api.Identifier id) {
        super(type, level);
        this.definition = definition;
        this.keystoneId = id;
    }

    @Override
    protected void registerGoals() {
        EntityAi ai = definition == null ? null : definition.ai();
        if (ai == null) return;
        for (EntityAi.Step step : ai.steps()) {
            switch (step.kind()) {
                case FLOAT -> goalSelector.addGoal(step.priority(), new FloatGoal(this));
                case PANIC -> goalSelector.addGoal(step.priority(), new PanicGoal(this, step.speed() > 0 ? step.speed() : 1.25));
                case WANDER -> goalSelector.addGoal(step.priority(), new WaterAvoidingRandomStrollGoal(this, step.speed() > 0 ? step.speed() : 1.0));
                case LOOK_AT_PLAYER -> goalSelector.addGoal(step.priority(), new LookAtPlayerGoal(this, Player.class, step.range() > 0 ? step.range() : 8.0f));
                case LOOK_AROUND -> goalSelector.addGoal(step.priority(), new RandomLookAroundGoal(this));
                case MELEE_ATTACK -> goalSelector.addGoal(step.priority(), new MeleeAttackGoal(this, step.speed() > 0 ? step.speed() : 1.0, true));
                case HURT_BY_TARGET -> targetSelector.addGoal(step.priority(), new HurtByTargetGoal(this));
                case NEAREST_PLAYER_TARGET -> targetSelector.addGoal(step.priority(), new NearestAttackableTargetGoal<>(this, Player.class, true));
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!spawnPosted && !level().isClientSide() && level() instanceof net.minecraft.server.level.ServerLevel sl) {
            spawnPosted = true;
            Wrappers.LivingW wrapped = new Wrappers.LivingW(this);
            Hooks.EVENTS.post(EntityEvents.SPAWN, new EntityEvents.Spawn() {
                @Override public dev.keystone.api.world.World world() { return new Wrappers.WorldW(sl); }
                @Override public dev.keystone.api.entity.Entity entity() { return wrapped; }
            });
        }
        if (definition != null && definition.onTick() != null && !level().isClientSide()) {
            try { definition.onTick().accept(new Wrappers.LivingW(this)); }
            catch (Throwable t) { dev.keystone.loader.KeystoneLoader.log("Entity onTick failed: " + t); }
        }
    }
}
