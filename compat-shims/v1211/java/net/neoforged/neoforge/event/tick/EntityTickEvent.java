package net.neoforged.neoforge.event.tick;

import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.event.entity.EntityEvent;
/** Keystone does not fire entity tick events yet. */
public abstract class EntityTickEvent extends EntityEvent {
    protected EntityTickEvent(Entity e) { super(e); }
    public static class Pre extends EntityTickEvent implements net.neoforged.bus.api.ICancellableEvent { public Pre(Entity e) { super(e); } }
    public static class Post extends EntityTickEvent { public Post(Entity e) { super(e); } }
}
