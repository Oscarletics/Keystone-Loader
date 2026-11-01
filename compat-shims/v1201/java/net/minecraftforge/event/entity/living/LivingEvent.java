package net.minecraftforge.event.entity.living;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.eventbus.api.Cancelable;
public class LivingEvent extends EntityEvent {
    private final LivingEntity living;
    public LivingEvent(LivingEntity e) { super(e); living = e; }
    @Override public LivingEntity getEntity() { return living; }
    /** Not fired by Keystone yet. */
    @Cancelable public static class LivingTickEvent extends LivingEvent { public LivingTickEvent(LivingEntity e) { super(e); } }
    /** Not fired by Keystone yet. */
    public static class LivingJumpEvent extends LivingEvent { public LivingJumpEvent(LivingEntity e) { super(e); } }
}
