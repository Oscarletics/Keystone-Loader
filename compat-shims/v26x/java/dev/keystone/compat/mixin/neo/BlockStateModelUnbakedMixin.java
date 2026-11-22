package dev.keystone.compat.mixin.neo;

import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.neoforged.neoforge.client.model.block.BlockStateModelHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Installs the custom {@code "type"} codec as soon as vanilla's Unbaked.CODEC is first created. */
@Mixin(BlockStateModel.Unbaked.class)
interface BlockStateModelUnbakedMixin {
    @Inject(method = "<clinit>", at = @At("RETURN"))
    private static void keystone$installCustomTypes(CallbackInfo ci) {
        BlockStateModelHooks.installCodecs();
    }
}
