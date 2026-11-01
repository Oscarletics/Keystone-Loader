package dev.keystone.adapter.v1201.mixin;

import dev.keystone.adapter.v1201.KeystonePayload;
import dev.keystone.adapter.v1201.Net1201;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerMixin {
    @Shadow public ServerPlayer player;

    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void keystone$payload(ServerboundCustomPayloadPacket packet, CallbackInfo ci) {
        KeystonePayload p = KeystonePayload.read(packet.getIdentifier(), packet.getData());
        if (p != null && Net1201.onServerPayload(player, p)) ci.cancel();
    }
}
