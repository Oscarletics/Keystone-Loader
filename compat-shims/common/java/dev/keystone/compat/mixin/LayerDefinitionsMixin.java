package dev.keystone.compat.mixin;

import com.google.common.collect.ImmutableMap;
import dev.keystone.compat.ClientContentHooks;
import java.util.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Adds converted mods' model layers to the entity model set. */
@Mixin(LayerDefinitions.class)
abstract class LayerDefinitionsMixin {
    @Inject(method = "createRoots", at = @At("RETURN"), cancellable = true)
    private static void keystone$layers(CallbackInfoReturnable<Map<ModelLayerLocation, LayerDefinition>> cir) {
        if (ClientContentHooks.LAYERS.isEmpty()) return;
        Map<ModelLayerLocation, LayerDefinition> m = new HashMap<>(cir.getReturnValue());
        ClientContentHooks.LAYERS.forEach((k, v) -> {
            try { m.put(k, v.get()); } catch (RuntimeException e) { dev.keystone.loader.KeystoneLoader.logError("Model layer " + k + " of a converted mod failed: " + e); }
        });
        cir.setReturnValue(ImmutableMap.copyOf(m));
    }
}
