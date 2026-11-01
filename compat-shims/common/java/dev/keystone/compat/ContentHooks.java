package dev.keystone.compat;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
/** Content registrations converted mods make that vanilla keeps in immutable tables. */
public final class ContentHooks {
    private ContentHooks() {}
    /** Default attributes of modded living entities (NeoForge EntityAttributeCreationEvent, Fabric FabricDefaultAttributeRegistry). */
    public static final Map<EntityType<? extends LivingEntity>, AttributeSupplier> ATTRIBUTES = new ConcurrentHashMap<>();
}
