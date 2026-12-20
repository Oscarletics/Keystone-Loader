package dev.keystone.adapter.v26.mixin;

import com.mojang.serialization.MapCodec;
import dev.keystone.adapter.v26.Render26;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Registers the {@code keystone:property} range property used by item models (26.1–26.3 and 26.4+). */
@Mixin(RangeSelectItemModelProperties.class)
public abstract class ItemModelPropertiesMixin {
    @SuppressWarnings("unchecked")
    @Inject(method = "bootstrap()V", at = @At("RETURN"), require = 0)
    private static void keystone$property(CallbackInfo ci) {
        try {
            var f = RangeSelectItemModelProperties.class.getDeclaredField("ID_MAPPER");
            f.setAccessible(true);
            var mapper = (ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends RangeSelectItemModelProperty>>) f.get(null);
            mapper.put(Identifier.fromNamespaceAndPath("keystone", "property"), Render26.KeystoneProperty.CODEC);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not register keystone:property", e);
        }
    }

    @Inject(method = "bootstrap(Lnet/minecraft/core/WritableRegistry;)V", at = @At("RETURN"), require = 0)
    private static void keystone$property264(WritableRegistry<MapCodec<? extends RangeSelectItemModelProperty>> registry, CallbackInfo ci) {
        Registry.register(registry, Identifier.fromNamespaceAndPath("keystone", "property"), Render26.KeystoneProperty.CODEC);
    }
}
