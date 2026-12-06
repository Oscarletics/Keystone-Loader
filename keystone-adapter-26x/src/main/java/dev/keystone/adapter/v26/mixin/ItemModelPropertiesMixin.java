package dev.keystone.adapter.v26.mixin;

import com.mojang.serialization.MapCodec;
import dev.keystone.adapter.v26.Render26;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Registers the {@code keystone:property} range property used by item models. */
@Mixin(RangeSelectItemModelProperties.class)
public abstract class ItemModelPropertiesMixin {
    @Shadow @Final private static ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends RangeSelectItemModelProperty>> ID_MAPPER;

    @Inject(method = "bootstrap", at = @At("RETURN"))
    private static void keystone$property(CallbackInfo ci) {
        ID_MAPPER.put(Identifier.fromNamespaceAndPath("keystone", "property"), Render26.KeystoneProperty.CODEC);
    }
}
