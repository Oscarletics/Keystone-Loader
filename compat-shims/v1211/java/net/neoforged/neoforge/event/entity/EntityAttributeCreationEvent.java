package net.neoforged.neoforge.event.entity;

import java.util.Map;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
public class EntityAttributeCreationEvent extends Event implements IModBusEvent {
    public void put(EntityType<? extends LivingEntity> type, AttributeSupplier s) { dev.keystone.compat.ContentHooks.ATTRIBUTES.put(type, s); }
    public Map<EntityType<? extends LivingEntity>, AttributeSupplier> getAttributes() { return dev.keystone.compat.ContentHooks.ATTRIBUTES; }
}
