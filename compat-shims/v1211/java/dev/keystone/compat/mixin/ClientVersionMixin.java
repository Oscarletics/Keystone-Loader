package dev.keystone.compat.mixin;

import dev.keystone.compat.ClientVersionHooks;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class ClientVersionMixin {
    @Inject(method = "handleLogin", at = @At("TAIL"))
    private void keystone$joined(ClientboundLoginPacket packet, CallbackInfo ci) { ClientVersionHooks.joined((ClientPacketListener) (Object) this); }

    @Inject(method = "handleCustomPayload(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V", at = @At("HEAD"), cancellable = true)
    private void keystone$payload(CustomPacketPayload payload, CallbackInfo ci) { if (ClientVersionHooks.clientPayload(payload)) ci.cancel(); }
}
