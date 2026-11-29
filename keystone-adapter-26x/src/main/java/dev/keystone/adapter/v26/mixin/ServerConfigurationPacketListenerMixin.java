package dev.keystone.adapter.v26.mixin;

import dev.keystone.compat.neoforge.NeoNet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Dispatch configuration-phase C2S payloads. {@code ServerGamePacketListenerImpl} overrides
 * {@code handleCustomPayload}, so this parent method only runs during the configuration phase.
 * Do not mention the configuration subclass here: loading it while transforming this parent
 * class causes a MixinTransformerError (class circularity).
 */
@Mixin(ServerCommonPacketListenerImpl.class)
abstract class ServerConfigurationPacketListenerMixin {
    @Shadow @Final protected net.minecraft.network.Connection connection;
    @Shadow @Final protected MinecraftServer server;

    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void keystone$configPayload(ServerboundCustomPayloadPacket packet, CallbackInfo ci) {
        if (NeoNet.handleConfig(packet.payload(), PacketFlow.SERVERBOUND, connection, null, server::execute)) ci.cancel();
    }
}
