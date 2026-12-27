package dev.keystone.compat.mixin.neo;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSources;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.neoforge.client.event.RegisterSpriteSourcesEvent;
import net.neoforged.neoforge.client.textures.NamespacedDirectoryLister;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SpriteSources.class)
abstract class SpriteSourcesMixin {
    @Inject(method = "bootstrap()V", at = @At("RETURN"), require = 0)
    private static void keystone$spriteSources(CallbackInfo ci) {
        ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends SpriteSource>> mapper =
                dev.keystone.compat.neoforge.IdMapperBridge.existing(SpriteSources.class);
        if (mapper != null) post(mapper);
    }

    @Inject(method = "bootstrap(Lnet/minecraft/core/WritableRegistry;)V", at = @At("RETURN"), require = 0)
    private static void keystone$spriteSources264(WritableRegistry<MapCodec<? extends SpriteSource>> registry, CallbackInfo ci) {
        post(dev.keystone.compat.neoforge.IdMapperBridge.registry(registry));
    }

    private static void post(ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends SpriteSource>> mapper) {
        RegisterSpriteSourcesEvent ev = new RegisterSpriteSourcesEvent(mapper);
        ev.register(NamespacedDirectoryLister.ID, NamespacedDirectoryLister.CODEC);
        dev.keystone.compat.neoforge.NeoForgeRuntime.postAll(ev);
    }
}
