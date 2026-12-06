package dev.keystone.adapter.v26.mixin;

import dev.keystone.adapter.v26.Render26;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Records Keystone entity render hooks whenever an entity's render state is made (once per frame). */
@Mixin(EntityRenderer.class)
public abstract class EntityRenderHookMixin {
    @Inject(method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;", at = @At("RETURN"))
    private void keystone$record(Entity entity, float partialTick, CallbackInfoReturnable<EntityRenderState> cir) {
        Render26.recordEntity(entity, cir.getReturnValue(), partialTick);
    }
}
