package dev.keystone.compat;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
/** Client content registrations of converted mods (model layers). */
public final class ClientContentHooks {
    private ClientContentHooks() {}
    public static final Map<ModelLayerLocation, Supplier<LayerDefinition>> LAYERS = new ConcurrentHashMap<>();
}
