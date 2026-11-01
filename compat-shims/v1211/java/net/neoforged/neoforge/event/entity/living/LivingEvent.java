package net.neoforged.neoforge.event.entity.living;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.EntityEvent;
public abstract class LivingEvent extends EntityEvent {
    protected LivingEvent(LivingEntity e) { super(e); }
    @Override public LivingEntity getEntity() { return (LivingEntity) super.getEntity(); }
}
