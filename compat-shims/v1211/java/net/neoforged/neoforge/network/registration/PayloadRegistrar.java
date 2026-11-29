package net.neoforged.neoforge.network.registration;

import dev.keystone.compat.neoforge.NeoNet;
import net.minecraft.network.*;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
/** Registers play and configuration payloads through Keystone's networking. */
public class PayloadRegistrar {
    private final String version;
    public PayloadRegistrar(String version) { this.version = version; }
    public <T extends CustomPacketPayload> PayloadRegistrar playToClient(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> h) { NeoNet.toClient(type, codec, h); return this; }
    public <T extends CustomPacketPayload> PayloadRegistrar playToClient(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) { NeoNet.toClient(type, codec, null); return this; }
    public <T extends CustomPacketPayload> PayloadRegistrar playToServer(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> h) { NeoNet.toServer(type, codec, h); return this; }
    public <T extends CustomPacketPayload> PayloadRegistrar playBidirectional(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> h) { NeoNet.toClient(type, codec, h); NeoNet.toServer(type, codec, h); return this; }
    public <T extends CustomPacketPayload> PayloadRegistrar playBidirectional(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> client, IPayloadHandler<T> server) { NeoNet.toClient(type, codec, client); NeoNet.toServer(type, codec, server); return this; }
    public <T extends CustomPacketPayload> PayloadRegistrar commonToClient(CustomPacketPayload.Type<T> type, StreamCodec<? super FriendlyByteBuf, T> codec, IPayloadHandler<T> h) { NeoNet.toClient(type, codec, h); NeoNet.toClientConfig(type, codec, h); return this; }
    public <T extends CustomPacketPayload> PayloadRegistrar commonToClient(CustomPacketPayload.Type<T> type, StreamCodec<? super FriendlyByteBuf, T> codec) { NeoNet.toClient(type, codec, null); NeoNet.toClientConfig(type, codec, null); return this; }
    public <T extends CustomPacketPayload> PayloadRegistrar commonToServer(CustomPacketPayload.Type<T> type, StreamCodec<? super FriendlyByteBuf, T> codec, IPayloadHandler<T> h) { NeoNet.toServer(type, codec, h); NeoNet.toServerConfig(type, codec, h); return this; }
    public <T extends CustomPacketPayload> PayloadRegistrar commonBidirectional(CustomPacketPayload.Type<T> type, StreamCodec<? super FriendlyByteBuf, T> codec, IPayloadHandler<T> h) { return commonToClient(type, codec, h).commonToServer(type, codec, h); }
    public <T extends CustomPacketPayload> PayloadRegistrar commonBidirectional(CustomPacketPayload.Type<T> type, StreamCodec<? super FriendlyByteBuf, T> codec, IPayloadHandler<T> client, IPayloadHandler<T> server) { return commonToClient(type, codec, client).commonToServer(type, codec, server); }
    public <T extends CustomPacketPayload> PayloadRegistrar configurationToClient(CustomPacketPayload.Type<T> type, StreamCodec<? super FriendlyByteBuf, T> codec, IPayloadHandler<T> h) { NeoNet.toClientConfig(type, codec, h); return this; }
    public <T extends CustomPacketPayload> PayloadRegistrar configurationToClient(CustomPacketPayload.Type<T> type, StreamCodec<? super FriendlyByteBuf, T> codec) { NeoNet.toClientConfig(type, codec, null); return this; }
    public <T extends CustomPacketPayload> PayloadRegistrar configurationToServer(CustomPacketPayload.Type<T> type, StreamCodec<? super FriendlyByteBuf, T> codec, IPayloadHandler<T> h) { NeoNet.toServerConfig(type, codec, h); return this; }
    public <T extends CustomPacketPayload> PayloadRegistrar configurationBidirectional(CustomPacketPayload.Type<T> type, StreamCodec<? super FriendlyByteBuf, T> codec, IPayloadHandler<T> h) { NeoNet.toClientConfig(type, codec, h); NeoNet.toServerConfig(type, codec, h); return this; }
    public <T extends CustomPacketPayload> PayloadRegistrar configurationBidirectional(CustomPacketPayload.Type<T> type, StreamCodec<? super FriendlyByteBuf, T> codec, IPayloadHandler<T> client, IPayloadHandler<T> server) { NeoNet.toClientConfig(type, codec, client); NeoNet.toServerConfig(type, codec, server); return this; }
    public PayloadRegistrar versioned(String v) { return new PayloadRegistrar(v); }
    public PayloadRegistrar optional() { return this; }
    public PayloadRegistrar executesOn(HandlerThread t) { return this; }
}
