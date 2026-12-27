package dev.keystone.compat.mixin.neo;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SpecialModelRenderers.class)
abstract class SpecialModelRenderersMixin {
    @Inject(method = "bootstrap()V", at = @At("RETURN"), require = 0)
    private static void keystone$specialRenderers(CallbackInfo ci) {
        ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> mapper =
                dev.keystone.compat.neoforge.IdMapperBridge.existing(SpecialModelRenderers.class);
        if (mapper != null) dev.keystone.compat.neoforge.NeoForgeRuntime.postAll(new RegisterSpecialModelRendererEvent(mapper));
    }

    @Inject(method = "bootstrap(Lnet/minecraft/core/WritableRegistry;)V", at = @At("RETURN"), require = 0)
    private static void keystone$specialRenderers264(WritableRegistry<MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> registry, CallbackInfo ci) {
        dev.keystone.compat.neoforge.NeoForgeRuntime.postAll(new RegisterSpecialModelRendererEvent(
                dev.keystone.compat.neoforge.IdMapperBridge.registry(registry)));
    }
}
