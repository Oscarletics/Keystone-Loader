package net.minecraftforge.network.simple;

import io.netty.buffer.Unpooled;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.*;
import net.minecraft.network.protocol.game.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.*;
/** Forge SimpleChannel over Minecraft custom payload packets: one byte message index, then the message. */
public class SimpleChannel {
    record Msg<M>(int index, Class<M> type, BiConsumer<M, FriendlyByteBuf> enc, Function<FriendlyByteBuf, M> dec, BiConsumer<M, Supplier<NetworkEvent.Context>> handler) {}
    private final ResourceLocation name;
    private final Map<Integer, Msg<?>> byIndex = new ConcurrentHashMap<>();
    private final Map<Class<?>, Msg<?>> byType = new ConcurrentHashMap<>();
    public SimpleChannel(ResourceLocation name) {
        this.name = name;
        ServerPlayNetworking.registerGlobalReceiver(name, (server, player, h, buf, sender) -> handle(buf, new NetworkEvent.Context(NetworkDirection.PLAY_TO_SERVER, player, server, null)));
        if (!"server".equals(System.getProperty("keystone.side"))) dev.keystone.compat.forge.ForgeClientNet.listen(this, name);
    }
    public ResourceLocation keystone$name() { return name; }
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void handle(FriendlyByteBuf buf, NetworkEvent.Context ctx) {
        Msg m = byIndex.get((int) buf.readUnsignedByte());
        if (m == null) return;
        Object msg = m.dec().apply(buf);
        m.handler().accept(msg, (Supplier<NetworkEvent.Context>) () -> ctx);
    }
    public <M> IndexedMessageCodec.MessageHandler<M> registerMessage(int index, Class<M> type, BiConsumer<M, FriendlyByteBuf> enc, Function<FriendlyByteBuf, M> dec, BiConsumer<M, Supplier<NetworkEvent.Context>> handler) {
        Msg<M> m = new Msg<>(index, type, enc, dec, handler); byIndex.put(index, m); byType.put(type, m); return new IndexedMessageCodec.MessageHandler<>();
    }
    public <M> IndexedMessageCodec.MessageHandler<M> registerMessage(int index, Class<M> type, BiConsumer<M, FriendlyByteBuf> enc, Function<FriendlyByteBuf, M> dec, BiConsumer<M, Supplier<NetworkEvent.Context>> handler, Optional<NetworkDirection> dir) { return registerMessage(index, type, enc, dec, handler); }
    public <M> MessageBuilder<M> messageBuilder(Class<M> type, int index) { return new MessageBuilder<>(this, type, index); }
    public <M> MessageBuilder<M> messageBuilder(Class<M> type, int index, NetworkDirection dir) { return new MessageBuilder<>(this, type, index); }
    @SuppressWarnings({"unchecked", "rawtypes"})
    public FriendlyByteBuf keystone$encode(Object msg) {
        Msg m = byType.get(msg.getClass());
        if (m == null) throw new IllegalArgumentException("Message " + msg.getClass().getName() + " is not registered on channel " + name);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeByte(m.index()); m.enc().accept(msg, buf);
        return buf;
    }
    public <M> void sendTo(M msg, Connection conn, NetworkDirection dir) {
        FriendlyByteBuf b = keystone$encode(msg);
        conn.send(dir == NetworkDirection.PLAY_TO_CLIENT ? new ClientboundCustomPayloadPacket(name, b) : new ServerboundCustomPayloadPacket(name, b));
    }
    public <M> void sendToServer(M msg) { dev.keystone.compat.forge.ForgeClientNet.send(name, keystone$encode(msg)); }
    @SuppressWarnings("unchecked")
    public <M> void send(PacketDistributor.PacketTarget t, M msg) {
        net.minecraft.server.MinecraftServer s = dev.keystone.compat.GameHooks.server();
        switch (t.d.kind) {
            case 0 -> ServerPlayNetworking.send((ServerPlayer) t.arg, name, keystone$encode(msg));
            case 2 -> sendToServer(msg);
            default -> { if (s != null) for (ServerPlayer p : s.getPlayerList().getPlayers()) {
                boolean ok = switch (t.d.kind) {
                    case 3 -> p.level().dimension().equals(t.arg);
                    case 4 -> p != t.arg && p.level() == ((net.minecraft.world.entity.Entity) t.arg).level();
                    case 5 -> p.level() == ((net.minecraft.world.entity.Entity) t.arg).level();
                    case 6 -> p.level() == ((net.minecraft.world.level.chunk.LevelChunk) t.arg).getLevel();
                    default -> true; };
                if (ok) ServerPlayNetworking.send(p, name, keystone$encode(msg)); } }
        }
    }
    public <M> void reply(M msg, NetworkEvent.Context ctx) { if (ctx.getSender() != null) ServerPlayNetworking.send(ctx.getSender(), name, keystone$encode(msg)); else sendToServer(msg); }
    public boolean isRemotePresent(Connection c) { return true; }

    public static class MessageBuilder<M> {
        private final SimpleChannel ch; private final Class<M> type; private final int index;
        private BiConsumer<M, FriendlyByteBuf> enc = (m, b) -> {}; private Function<FriendlyByteBuf, M> dec; private BiConsumer<M, Supplier<NetworkEvent.Context>> handler = (m, c) -> {};
        MessageBuilder(SimpleChannel ch, Class<M> type, int index) { this.ch = ch; this.type = type; this.index = index; }
        public MessageBuilder<M> encoder(BiConsumer<M, FriendlyByteBuf> e) { enc = e; return this; }
        public MessageBuilder<M> decoder(Function<FriendlyByteBuf, M> d) { dec = d; return this; }
        public MessageBuilder<M> consumerMainThread(BiConsumer<M, Supplier<NetworkEvent.Context>> h) { handler = (m, c) -> { c.get().enqueueWork(() -> h.accept(m, c)); c.get().setPacketHandled(true); }; return this; }
        public MessageBuilder<M> consumerNetworkThread(BiConsumer<M, Supplier<NetworkEvent.Context>> h) { handler = h; return this; }
        public MessageBuilder<M> consumer(BiConsumer<M, Supplier<NetworkEvent.Context>> h) { handler = h; return this; }
        public void add() { ch.registerMessage(index, type, enc, dec, handler); }
    }
}
