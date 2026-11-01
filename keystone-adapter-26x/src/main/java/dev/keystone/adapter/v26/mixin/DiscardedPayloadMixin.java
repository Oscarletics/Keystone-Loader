package dev.keystone.adapter.v26.mixin;

import dev.keystone.adapter.v26.Net26;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.DiscardedPayload;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Unknown custom payload ids fall back to DiscardedPayload.codec; Keystone channels get a real codec instead. */
@Mixin(DiscardedPayload.class)
abstract class DiscardedPayloadMixin {
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "codec", at = @At("HEAD"), cancellable = true)
    private static void keystone$codec(Identifier id, int maxSize, CallbackInfoReturnable<StreamCodec> cir) {
        StreamCodec c = Net26.codecFor(id);
        if (c != null) cir.setReturnValue(c);
    }
}
