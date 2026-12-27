package dev.keystone.compat.mixin.neo;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ConditionalItemModelProperties.class)
abstract class ConditionalItemModelPropertiesMixin {
    @Inject(method = "bootstrap()V", at = @At("RETURN"), require = 0)
    private static void keystone$condProps(CallbackInfo ci) {
        ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends ConditionalItemModelProperty>> mapper =
                dev.keystone.compat.neoforge.IdMapperBridge.existing(ConditionalItemModelProperties.class);
        if (mapper != null) dev.keystone.compat.neoforge.NeoForgeRuntime.postAll(new RegisterConditionalItemModelPropertyEvent(mapper));
    }

    @Inject(method = "bootstrap(Lnet/minecraft/core/WritableRegistry;)V", at = @At("RETURN"), require = 0)
    private static void keystone$condProps264(WritableRegistry<MapCodec<? extends ConditionalItemModelProperty>> registry, CallbackInfo ci) {
        dev.keystone.compat.neoforge.NeoForgeRuntime.postAll(new RegisterConditionalItemModelPropertyEvent(
                dev.keystone.compat.neoforge.IdMapperBridge.registry(registry)));
    }
}
