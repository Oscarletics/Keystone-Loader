package dev.keystone.adapter.v1201.mixin;

import dev.keystone.adapter.v1201.ClientNet1201;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class ClientDisconnectMixin {
    @Inject(method = "onDisconnect", at = @At("HEAD"))
    private void keystone$disconnect(Component reason, CallbackInfo ci) {
        ClientNet1201.onDisconnect();
    }
}
