package dev.keystone.compat.mixin.neo;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.neoforge.client.event.RegisterItemModelsEvent;
import net.neoforged.neoforge.client.model.item.DynamicFluidContainerModel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Posts RegisterItemModelsEvent and registers NeoForge's fluid_container item model type. */
@Mixin(ItemModels.class)
abstract class ItemModelsMixin {
    @Shadow @Final private static ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends ItemModel.Unbaked>> ID_MAPPER;

    @Inject(method = "bootstrap", at = @At("RETURN"))
    private static void keystone$itemModels(CallbackInfo ci) {
        RegisterItemModelsEvent ev = new RegisterItemModelsEvent(ID_MAPPER);
        ev.register(Identifier.fromNamespaceAndPath("neoforge", "fluid_container"), DynamicFluidContainerModel.Unbaked.MAP_CODEC);
        dev.keystone.compat.neoforge.NeoForgeRuntime.postAll(ev);
    }
}
