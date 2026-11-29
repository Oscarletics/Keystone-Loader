package net.neoforged.neoforge.event;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules; // not26x
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.EffectCure; // not26x

/**
 * The EventHooks members Keystone supports, answering as NeoForge does when no listener changes the outcome
 * (EntityMobGriefingEvent and MobEffectEvent.Remove are not posted).
 */
public final class EventHooks {
    private EventHooks() {}
    /** The mobGriefing game rule decides (NeoForge's default). */
    public static boolean canEntityGrief(Level level, Entity entity) { return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING); } // not26x
    //26x public static boolean canEntityGrief(Level level, Entity entity) { return !(level instanceof net.minecraft.server.level.ServerLevel sl) || sl.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.MOB_GRIEFING); }
    /** @return true if a listener cancelled the removal; never, as the event is not posted */
    public static boolean onEffectRemoved(LivingEntity entity, MobEffectInstance effect, EffectCure cure) { return false; } // not26x
}
