package net.neoforged.neoforge.client;

import com.google.common.collect.ImmutableMap;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import org.slf4j.LoggerFactory;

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

    public static Map<Fluid, FluidModel> gatherFluidModels(Map<Fluid, FluidModel> models, MaterialBaker materials) {
        Map<Fluid, FluidModel> out = new HashMap<>(models);
        dev.keystone.compat.neoforge.NeoForgeRuntime.postAll(new RegisterFluidModelsEvent(out, materials));
        for (Fluid fluid : BuiltInRegistries.FLUID) {
            if (fluid != Fluids.EMPTY && !out.containsKey(fluid))
                LoggerFactory.getLogger("Keystone").warn("Missing FluidModel for fluid '{}'", fluid);
        }
        return Map.copyOf(out);
    }
}
