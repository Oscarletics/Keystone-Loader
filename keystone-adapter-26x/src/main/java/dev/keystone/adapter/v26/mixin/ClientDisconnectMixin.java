package dev.keystone.adapter.v26.mixin;

import dev.keystone.adapter.v26.ClientNet26;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.DisconnectionDetails;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonPacketListenerImpl.class)
abstract class ClientDisconnectMixin {
    @Inject(method = "onDisconnect", at = @At("HEAD"))
    private void keystone$disconnect(DisconnectionDetails details, CallbackInfo ci) {
        ClientNet26.onDisconnect();
    }
}
