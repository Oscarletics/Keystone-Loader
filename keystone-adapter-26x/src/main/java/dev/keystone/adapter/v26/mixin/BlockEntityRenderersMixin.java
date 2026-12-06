package dev.keystone.adapter.v26.mixin;

import dev.keystone.adapter.v26.Render26;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.Map;

@Mixin(BlockEntityRenderers.class)
public class BlockEntityRenderersMixin {
    @Inject(method = "createEntityRenderers", at = @At("RETURN"), cancellable = true)
    private static void keystone$renderers(BlockEntityRendererProvider.Context ctx, CallbackInfoReturnable<Map<BlockEntityType<?>, BlockEntityRenderer<?, ?>>> cir) {
        Map<BlockEntityType<?>, BlockEntityRenderer<?, ?>> map = new HashMap<>(cir.getReturnValue());
        Render26.addBlockEntityRenderers(ctx, map);
        cir.setReturnValue(map);
    }
}
