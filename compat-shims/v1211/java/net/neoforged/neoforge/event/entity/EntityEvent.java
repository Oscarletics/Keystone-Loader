package net.neoforged.neoforge.event.entity;

import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.Event;
public abstract class EntityEvent extends Event {
    private final Entity entity;
    protected EntityEvent(Entity e) { entity = e; }
    public Entity getEntity() { return entity; }
}
