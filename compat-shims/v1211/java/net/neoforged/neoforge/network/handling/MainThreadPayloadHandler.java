package net.neoforged.neoforge.network.handling;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Runs the wrapped handler on the game thread. */
public record MainThreadPayloadHandler<T extends CustomPacketPayload>(IPayloadHandler<T> handler) implements IPayloadHandler<T> {
    @Override public void handle(T payload, IPayloadContext context) { context.enqueueWork(() -> handler.handle(payload, context)); }
}
