package dev.keystone.compat.mixin.neo;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RangeSelectItemModelProperties.class)
abstract class RangeSelectItemModelPropertiesMixin {
    @Inject(method = "bootstrap()V", at = @At("RETURN"), require = 0)
    private static void keystone$rangeProps(CallbackInfo ci) {
        ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends RangeSelectItemModelProperty>> mapper =
                dev.keystone.compat.neoforge.IdMapperBridge.existing(RangeSelectItemModelProperties.class);
        if (mapper != null) dev.keystone.compat.neoforge.NeoForgeRuntime.postAll(new RegisterRangeSelectItemModelPropertyEvent(mapper));
    }

    @Inject(method = "bootstrap(Lnet/minecraft/core/WritableRegistry;)V", at = @At("RETURN"), require = 0)
    private static void keystone$rangeProps264(WritableRegistry<MapCodec<? extends RangeSelectItemModelProperty>> registry, CallbackInfo ci) {
        dev.keystone.compat.neoforge.NeoForgeRuntime.postAll(new RegisterRangeSelectItemModelPropertyEvent(
                dev.keystone.compat.neoforge.IdMapperBridge.registry(registry)));
    }
}
