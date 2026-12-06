package dev.keystone.adapter.v1211.mixin;

import dev.keystone.adapter.v1211.EntityRenderers1211;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.Map;

@Mixin(EntityRenderers.class)
public class EntityRenderersMixin {
    @Inject(method = "createEntityRenderers", at = @At("RETURN"), cancellable = true)
    private static void keystone$renderers(EntityRendererProvider.Context ctx, CallbackInfoReturnable<Map<EntityType<?>, EntityRenderer<?>>> cir) {
        Map<EntityType<?>, EntityRenderer<?>> map = new HashMap<>(cir.getReturnValue());
        EntityRenderers1211.addTo(ctx, map);
        cir.setReturnValue(map);
    }
}
