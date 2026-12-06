package dev.keystone.adapter.v1211.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.keystone.adapter.v1211.Render1211;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs Keystone entity render hooks after each entity is drawn. */
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void keystone$entityHooks(Entity e, double x, double y, double z, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light, CallbackInfo ci) {
        Render1211.renderEntity(e, x, y, z, pt, ps, buf, light);
    }
}
