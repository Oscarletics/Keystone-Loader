package dev.keystone.compat.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Built-in-entity item models use the renderer a NeoForge mod registered through IClientItemExtensions. */
@Mixin(BlockEntityWithoutLevelRenderer.class)
abstract class CustomItemRendererMixin {
    @Inject(method = "renderByItem", at = @At("HEAD"), cancellable = true)
    private void keystone$custom(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buf, int light, int overlay, CallbackInfo ci) {
        if (IClientItemExtensions.KEYSTONE$BY_ITEM.isEmpty()) return;
        BlockEntityWithoutLevelRenderer r = IClientItemExtensions.of(stack).getCustomRenderer();
        if (r != null && r != (Object) this) { r.renderByItem(stack, ctx, pose, buf, light, overlay); ci.cancel(); }
    }
}
