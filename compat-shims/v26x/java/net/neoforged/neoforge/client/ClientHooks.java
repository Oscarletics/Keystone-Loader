package net.neoforged.neoforge.client;

import com.google.common.collect.ImmutableMap;
import java.util.function.Supplier;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/** Partial 26.3 ClientHooks; remaining members are filled in as stubs. */
@dev.keystone.compat.StubRest
public final class ClientHooks {
    private ClientHooks() {}

    public static void registerLayerDefinition(ModelLayerLocation loc, Supplier<LayerDefinition> sup) {
        dev.keystone.compat.ClientContentHooks.LAYERS.put(loc, sup);
    }

    public static void loadLayerDefinitions(ImmutableMap.Builder<ModelLayerLocation, LayerDefinition> builder) {
        dev.keystone.compat.ClientContentHooks.LAYERS.forEach((k, v) -> builder.put(k, v.get()));
    }
}
