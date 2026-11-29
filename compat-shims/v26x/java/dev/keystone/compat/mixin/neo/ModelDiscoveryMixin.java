package dev.keystone.compat.mixin.neo;

import it.unimi.dsi.fastutil.objects.Object2ObjectFunction;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import net.minecraft.client.resources.model.ModelDiscovery;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Official NeoForge: {@code getOrCreateModel} must not use {@code computeIfAbsent} (re-entrant discovery), and
 * newly wrapped models may resolve extra dependencies (custom loaders such as Traveler's Backpack).
 */
@Mixin(ModelDiscovery.class)
public abstract class ModelDiscoveryMixin {
    @Shadow @Final
    private Object2ObjectMap<Identifier, ModelDiscovery.ModelWrapper> modelWrappers;
    @Shadow @Final
    private Object2ObjectFunction<Identifier, ModelDiscovery.ModelWrapper> uncachedResolver;
    @Shadow @Final
    private ResolvableModel.Resolver resolver;

    @Inject(method = "getOrCreateModel", at = @At("HEAD"), cancellable = true)
    private void keystone$getOrCreate(Identifier id, CallbackInfoReturnable<ModelDiscovery.ModelWrapper> cir) {
        ModelDiscovery.ModelWrapper existing = modelWrappers.get(id);
        if (existing != null) {
            cir.setReturnValue(existing);
            return;
        }
        ModelDiscovery.ModelWrapper wrapper = uncachedResolver.get(id);
        modelWrappers.put(id, wrapper);
        cir.setReturnValue(wrapper);
    }

    @Inject(method = "createAndQueueWrapper", at = @At("RETURN"))
    private void keystone$resolve(Identifier id, UnbakedModel rawModel, CallbackInfoReturnable<ModelDiscovery.ModelWrapper> cir) {
        if (rawModel instanceof ResolvableModel resolvable) resolvable.resolveDependencies(resolver);
    }
}
