package dev.keystone.adapter.v26.mixin;

import dev.keystone.compat.neoforge.NeoNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientConfigurationPacketListenerImpl;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dispatch NeoForge / Fabric configuration-phase S2C payloads. */
@Mixin(ClientConfigurationPacketListenerImpl.class)
abstract class ClientConfigurationPacketListenerMixin {
    @Inject(method = "handleCustomPayload(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V", at = @At("HEAD"), cancellable = true)
    private void keystone$configPayload(CustomPacketPayload payload, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        Connection connection = ((ClientCommonConnectionAccess) this).keystone$connection();
        if (NeoNet.handleConfig(payload, PacketFlow.CLIENTBOUND, connection, mc.player, mc::execute)) ci.cancel();
    }
}
