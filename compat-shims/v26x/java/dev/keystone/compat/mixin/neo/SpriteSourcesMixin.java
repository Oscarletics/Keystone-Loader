package dev.keystone.compat.mixin.neo;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSources;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.neoforge.client.event.RegisterSpriteSourcesEvent;
import net.neoforged.neoforge.client.textures.NamespacedDirectoryLister;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SpriteSources.class)
abstract class SpriteSourcesMixin {
    @Shadow @Final private static ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends SpriteSource>> ID_MAPPER;

    @Inject(method = "bootstrap", at = @At("RETURN"))
    private static void keystone$spriteSources(CallbackInfo ci) {
        RegisterSpriteSourcesEvent ev = new RegisterSpriteSourcesEvent(ID_MAPPER);
        ev.register(NamespacedDirectoryLister.ID, NamespacedDirectoryLister.CODEC);
        dev.keystone.compat.neoforge.NeoForgeRuntime.postAll(ev);
    }
}
