package dev.keystone.adapter.v26.mixin;

import dev.keystone.adapter.v26.Entities26;
import dev.keystone.adapter.v26.EntityRenderers26;
import dev.keystone.adapter.v26.MobModels;
import dev.keystone.api.entity.EntityDefinition;
import dev.keystone.api.entity.MobModel;
import net.minecraft.client.model.geom.LayerDefinitions;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.Map;

@Mixin(LayerDefinitions.class)
public class LayerDefinitionsMixin {
    @Inject(method = "createRoots", at = @At("RETURN"), cancellable = true)
    private static void keystone$layers(CallbackInfoReturnable<Map<ModelLayerLocation, LayerDefinition>> cir) {
        Map<ModelLayerLocation, LayerDefinition> map = new HashMap<>(cir.getReturnValue());
        map.put(EntityRenderers26.MITE, MobModels.layer(MobModel.mite()));
        for (var e : Entities26.DEFINITIONS.entrySet()) {
            if (e.getValue().kind() != EntityDefinition.Kind.MOB) continue;
            map.put(EntityRenderers26.layer(e.getKey()), MobModels.layer(MobModels.resolve(e.getValue())));
        }
        cir.setReturnValue(map);
    }
}
