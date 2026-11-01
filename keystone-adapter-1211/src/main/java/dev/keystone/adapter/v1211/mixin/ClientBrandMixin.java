package dev.keystone.adapter.v1211.mixin;

import net.minecraft.client.ClientBrandRetriever;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Client brand: F3 shows "26.3/keystone", the title screen says "(Modded)", servers see "keystone". */
@Mixin(ClientBrandRetriever.class)
abstract class ClientBrandMixin {
    @Inject(method = "getClientModName", at = @At("HEAD"), cancellable = true)
    private static void keystone$brand(CallbackInfoReturnable<String> cir) { cir.setReturnValue("keystone"); }
}
