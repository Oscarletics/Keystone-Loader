package dev.keystone.compat.mixin.neo;

import com.mojang.datafixers.util.Pair;
import java.io.Reader;
import java.util.Map;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.neoforged.neoforge.client.model.UnbakedModelParser;
import net.neoforged.neoforge.client.model.block.BlockStateModelHooks;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Posts {@code ModelEvent.RegisterLoaders} before models are read, and parses each model JSON
 * through {@link UnbakedModelParser} so custom loaders (e.g. {@code travelersbackpack:backpack}) apply.
 */
@Mixin(ModelManager.class)
abstract class ModelManagerMixin {
    @Shadow @Final private static Logger LOGGER;
    @Shadow @Final private static FileToIdConverter MODEL_LISTER;

    @Inject(method = "reload", at = @At("HEAD"))
    private void keystone$initBeforeReload(CallbackInfoReturnable<?> cir) {
        UnbakedModelParser.init();
        BlockStateModelHooks.init();
    }

    @Inject(method = "loadBlockModels", at = @At("HEAD"))
    private static void keystone$initLoaders(ResourceManager resources, java.util.concurrent.Executor executor, CallbackInfoReturnable<?> cir) {
        UnbakedModelParser.init();
        BlockStateModelHooks.init();
    }

    @Inject(method = "lambda$loadBlockModels$2", at = @At("HEAD"), cancellable = true)
    private static void keystone$parseLoader(Map.Entry<?, ?> entry, CallbackInfoReturnable<Pair<Identifier, UnbakedModel>> cir) {
        Identifier file = (Identifier) entry.getKey();
        Identifier id = MODEL_LISTER.fileToId(file);
        try (Reader reader = ((Resource) entry.getValue()).openAsReader()) {
            cir.setReturnValue(Pair.of(id, UnbakedModelParser.parse(reader)));
        } catch (Exception e) {
            LOGGER.error("Failed to load model {}", file, e);
            cir.setReturnValue(null);
        }
    }
}
