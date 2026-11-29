package net.neoforged.neoforge.client.network;

import dev.keystone.compat.neoforge.NeoNet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Official 26.x client entry for play-phase C2S custom payloads. */
public final class ClientPacketDistributor {
    private ClientPacketDistributor() {}

    public static void sendToServer(CustomPacketPayload payload, CustomPacketPayload... more) {
        NeoNet.sendToServer(payload);
        for (CustomPacketPayload extra : more) NeoNet.sendToServer(extra);
    }
}
