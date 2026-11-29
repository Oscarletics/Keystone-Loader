package dev.keystone.adapter.v26.mixin;

import dev.keystone.compat.neoforge.RegistryIdSyncPayload;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Send built-in registry id order during configuration so the client matches the dedicated server. */
@Mixin(ServerConfigurationPacketListenerImpl.class)
abstract class ServerConfigurationStartMixin {
    @Inject(method = "startConfiguration", at = @At("TAIL"))
    private void keystone$syncRegistryIds(CallbackInfo ci) {
        // The codec is installed by NeoForgePayloads.registerCodecs() (26.3 compat
        // runtime). Sending without it uses the unknown-id DiscardedPayload codec and
        // disconnects the client. Native-only runs (any 26.x) do not need this sync.
        if (!dev.keystone.compat.neoforge.NeoForgePayloads.codecsRegistered()) return;
        ((net.minecraft.server.network.ServerCommonPacketListenerImpl) (Object) this)
                .send(new ClientboundCustomPayloadPacket(RegistryIdSyncPayload.capture()));
    }
}
