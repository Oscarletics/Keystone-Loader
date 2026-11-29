package dev.keystone.compat.mixin.neo;

import dev.keystone.compat.ClientContentHooks;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * LayerDefinitions.createRoots() often runs before NeoForge client setup posts layer events.
 * Fall back to layers registered later by converted mods.
 */
@Mixin(EntityModelSet.class)
abstract class EntityModelSetMixin {
    @Shadow @Final private Map<ModelLayerLocation, LayerDefinition> roots;

    @Inject(method = "bakeLayer", at = @At("HEAD"), cancellable = true)
    private void keystone$modLayer(ModelLayerLocation loc, CallbackInfoReturnable<ModelPart> cir) {
        if (roots.containsKey(loc)) return;
        Supplier<LayerDefinition> s = ClientContentHooks.LAYERS.get(loc);
        if (s == null) return;
        try {
            cir.setReturnValue(s.get().bakeRoot());
        } catch (RuntimeException e) {
            dev.keystone.loader.KeystoneLoader.logError("Model layer " + loc + " of a converted mod failed: " + e);
        }
    }
}
