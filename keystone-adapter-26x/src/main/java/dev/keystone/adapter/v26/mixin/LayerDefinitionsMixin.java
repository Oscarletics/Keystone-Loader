package dev.keystone.adapter.v26.mixin;

import dev.keystone.adapter.v26.EntityRenderers26;
import dev.keystone.adapter.v26.KeystoneMiteModel;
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
        map.put(EntityRenderers26.MITE, KeystoneMiteModel.createBodyLayer());
        cir.setReturnValue(map);
    }
}
