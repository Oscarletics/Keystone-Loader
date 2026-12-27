package dev.keystone.compat.mixin.neo;

import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.neoforge.client.event.RegisterSelectItemModelPropertyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SelectItemModelProperties.class)
abstract class SelectItemModelPropertiesMixin {
    @Inject(method = "bootstrap()V", at = @At("RETURN"), require = 0)
    private static void keystone$selectProps(CallbackInfo ci) {
        ExtraCodecs.LateBoundIdMapper<Identifier, SelectItemModelProperty.Type<?, ?>> mapper =
                dev.keystone.compat.neoforge.IdMapperBridge.existing(SelectItemModelProperties.class);
        if (mapper != null) dev.keystone.compat.neoforge.NeoForgeRuntime.postAll(new RegisterSelectItemModelPropertyEvent(mapper));
    }

    @Inject(method = "bootstrap(Lnet/minecraft/core/WritableRegistry;)V", at = @At("RETURN"), require = 0)
    private static void keystone$selectProps264(WritableRegistry<SelectItemModelProperty.Type<?, ?>> registry, CallbackInfo ci) {
        dev.keystone.compat.neoforge.NeoForgeRuntime.postAll(new RegisterSelectItemModelPropertyEvent(
                dev.keystone.compat.neoforge.IdMapperBridge.registry(registry)));
    }
}
