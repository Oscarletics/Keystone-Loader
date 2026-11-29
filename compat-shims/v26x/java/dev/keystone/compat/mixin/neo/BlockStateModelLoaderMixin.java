package dev.keystone.compat.mixin.neo;

import java.util.concurrent.Executor;
import net.minecraft.client.resources.model.BlockStateModelLoader;
import net.minecraft.server.packs.resources.ResourceManager;
import net.neoforged.neoforge.client.model.block.BlockStateModelHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Posts {@code RegisterBlockStateModels} before blockstate JSON is read. */
@Mixin(BlockStateModelLoader.class)
abstract class BlockStateModelLoaderMixin {
    @Inject(method = "loadBlockStates", at = @At("HEAD"))
    private static void keystone$initTypes(ResourceManager resources, Executor executor, CallbackInfoReturnable<?> cir) {
        BlockStateModelHooks.init();
    }
}
