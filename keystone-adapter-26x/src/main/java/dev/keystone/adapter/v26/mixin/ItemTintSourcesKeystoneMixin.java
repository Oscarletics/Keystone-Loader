package dev.keystone.adapter.v26.mixin;

import com.mojang.serialization.MapCodec;
import dev.keystone.adapter.v26.Render26;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Registers the {@code keystone:tint} item tint source (26.1–26.3 ID_MAPPER and 26.4+ WritableRegistry). */
@Mixin(ItemTintSources.class)
public abstract class ItemTintSourcesKeystoneMixin {
    @SuppressWarnings("unchecked")
    @Inject(method = "bootstrap()V", at = @At("RETURN"), require = 0)
    private static void keystone$tint(CallbackInfo ci) {
        try {
            var f = ItemTintSources.class.getDeclaredField("ID_MAPPER");
            f.setAccessible(true);
            var mapper = (ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends ItemTintSource>>) f.get(null);
            mapper.put(Identifier.fromNamespaceAndPath("keystone", "tint"), Render26.KeystoneTint.CODEC);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not register keystone:tint", e);
        }
    }

    @Inject(method = "bootstrap(Lnet/minecraft/core/WritableRegistry;)V", at = @At("RETURN"), require = 0)
    private static void keystone$tint264(WritableRegistry<MapCodec<? extends ItemTintSource>> registry, CallbackInfo ci) {
        Registry.register(registry, Identifier.fromNamespaceAndPath("keystone", "tint"), Render26.KeystoneTint.CODEC);
    }
}
