package dev.keystone.compat.mixin.neo;

import com.google.gson.Gson;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.neoforged.neoforge.client.model.UnbakedModelParser;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the official UnbakedModel deserializer so model JSON may declare a custom {@code loader}. */
@Mixin(CuboidModel.class)
abstract class CuboidModelMixin {
    @Shadow @Final @Mutable static Gson GSON;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void keystone$registerLoaderDeserializer(CallbackInfo ci) {
        GSON = GSON.newBuilder().registerTypeAdapter(UnbakedModel.class, new UnbakedModelParser.Deserializer()).create();
        UnbakedModelParser.GSON = GSON;
    }
}
