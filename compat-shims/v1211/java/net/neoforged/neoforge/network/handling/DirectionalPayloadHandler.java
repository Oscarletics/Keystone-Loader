package net.neoforged.neoforge.network.handling;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
public record DirectionalPayloadHandler<T extends CustomPacketPayload>(IPayloadHandler<T> clientSide, IPayloadHandler<T> serverSide) implements IPayloadHandler<T> {
    @Override public void handle(T payload, IPayloadContext ctx) { (ctx.flow() == net.minecraft.network.protocol.PacketFlow.CLIENTBOUND ? clientSide : serverSide).handle(payload, ctx); }
}
