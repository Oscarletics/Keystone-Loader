package dev.keystone.adapter.v1201.mixin;

import dev.keystone.adapter.v1201.ClientNet1201;
import dev.keystone.adapter.v1201.KeystonePayload;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void keystone$payload(ClientboundCustomPayloadPacket packet, CallbackInfo ci) {
        KeystonePayload p = KeystonePayload.read(packet.getIdentifier(), packet.getData());
        if (p != null && ClientNet1201.onClientPayload(p)) ci.cancel();
    }
}
