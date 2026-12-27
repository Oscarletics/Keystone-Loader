package dev.keystone.compat.mixin.neo;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.neoforge.client.event.RegisterItemModelsEvent;
import net.neoforged.neoforge.client.model.item.DynamicFluidContainerModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Posts RegisterItemModelsEvent and registers NeoForge's fluid_container item model type. */
@Mixin(ItemModels.class)
abstract class ItemModelsMixin {
    @Inject(method = "bootstrap()V", at = @At("RETURN"), require = 0)
    private static void keystone$itemModels(CallbackInfo ci) {
        ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends ItemModel.Unbaked>> mapper =
                dev.keystone.compat.neoforge.IdMapperBridge.existing(ItemModels.class);
        if (mapper != null) post(mapper);
    }

    @Inject(method = "bootstrap(Lnet/minecraft/core/WritableRegistry;)V", at = @At("RETURN"), require = 0)
    private static void keystone$itemModels264(WritableRegistry<MapCodec<? extends ItemModel.Unbaked>> registry, CallbackInfo ci) {
        post(dev.keystone.compat.neoforge.IdMapperBridge.registry(registry));
    }

    private static void post(ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends ItemModel.Unbaked>> mapper) {
        RegisterItemModelsEvent ev = new RegisterItemModelsEvent(mapper);
        ev.register(Identifier.fromNamespaceAndPath("neoforge", "fluid_container"), DynamicFluidContainerModel.Unbaked.MAP_CODEC);
        dev.keystone.compat.neoforge.NeoForgeRuntime.postAll(ev);
    }
}
