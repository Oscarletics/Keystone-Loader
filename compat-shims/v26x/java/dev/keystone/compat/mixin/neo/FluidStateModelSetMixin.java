package dev.keystone.compat.mixin.neo;

import java.util.Map;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.FluidStateModelSet;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.ClientHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets NeoForge mods register FluidModels after vanilla water/lava are baked. */
@Mixin(FluidStateModelSet.class)
abstract class FluidStateModelSetMixin {
    @Inject(method = "bake", at = @At("RETURN"), cancellable = true)
    private static void keystone$modFluids(MaterialBaker baker, CallbackInfoReturnable<Map<Fluid, FluidModel>> cir) {
        cir.setReturnValue(ClientHooks.gatherFluidModels(cir.getReturnValue(), baker));
    }
}
