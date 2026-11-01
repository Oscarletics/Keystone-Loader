package dev.keystone.adapter.v1211.mixin;

import dev.keystone.adapter.v1211.Net1211;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.DiscardedPayload;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Unknown custom payload ids fall back to DiscardedPayload.codec; Keystone channels get a real codec instead. */
@Mixin(DiscardedPayload.class)
abstract class DiscardedPayloadMixin {
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "codec", at = @At("HEAD"), cancellable = true)
    private static void keystone$codec(ResourceLocation id, int maxSize, CallbackInfoReturnable<StreamCodec> cir) {
        StreamCodec c = Net1211.codecFor(id);
        if (c != null) cir.setReturnValue(c);
    }
}
