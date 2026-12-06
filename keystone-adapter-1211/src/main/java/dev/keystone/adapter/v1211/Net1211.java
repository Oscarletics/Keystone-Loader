package dev.keystone.adapter.v1211;

import dev.keystone.api.entity.Player;
import dev.keystone.api.network.Networking;
import dev.keystone.api.network.PacketBuffer;
import dev.keystone.api.network.PacketCodec;
import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.discovery.ModDiscovery;
import dev.keystone.manifest.ModManifest;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/** Networking on 1211: typed channels over vanilla custom payloads, plus the Keystone login handshake. */
public final class Net1211 {
    static final Logger LOG = LoggerFactory.getLogger("Keystone");
    static final ResourceLocation HELLO = ResourceLocation.fromNamespaceAndPath("keystone", "hello");
    static final ResourceLocation OPEN_SCREEN = ResourceLocation.fromNamespaceAndPath("keystone", "open_screen");
    static final ResourceLocation CONFIG_SYNC = ResourceLocation.fromNamespaceAndPath("keystone", "config_sync");
    static final ResourceLocation CONFIG_CHANGE = ResourceLocation.fromNamespaceAndPath("keystone", "config_change");
    static final ResourceLocation OPEN_CONFIG = ResourceLocation.fromNamespaceAndPath("keystone", "open_config");
    static final ResourceLocation DATA_SYNC = ResourceLocation.fromNamespaceAndPath("keystone", "data_sync");
    /** Seconds a joining player has to answer the handshake before being told to install Keystone. */
    static final int HANDSHAKE_TICKS = 100;

    record Channel(ResourceLocation id, Class<?> type, Networking.Direction dir, PacketCodec<Object> codec, BiConsumer<Object, Player> handler) {}
    static final Map<ResourceLocation, Channel> CHANNELS = new ConcurrentHashMap<>();
    static final Map<Class<?>, Channel> BY_TYPE = new ConcurrentHashMap<>();
    static final java.util.concurrent.atomic.AtomicInteger HANDSHAKES_PASSED = new java.util.concurrent.atomic.AtomicInteger();
    private static final Map<UUID, Integer> PENDING = new ConcurrentHashMap<>();

    private Net1211() {}

    /** Called by the DiscardedPayload mixin for unknown ids: claim Keystone's ones. */
    public static StreamCodec<FriendlyByteBuf, KeystonePayload> codecFor(ResourceLocation id) {
        if (id.equals(HELLO) || id.equals(OPEN_SCREEN) || id.equals(CONFIG_SYNC) || id.equals(CONFIG_CHANGE) || id.equals(OPEN_CONFIG) || id.equals(DATA_SYNC) || CHANNELS.containsKey(id)) return KeystonePayload.codec(id);
        @SuppressWarnings("unchecked") StreamCodec<FriendlyByteBuf, KeystonePayload> fabric = (StreamCodec<FriendlyByteBuf, KeystonePayload>) (StreamCodec<?, ?>) dev.keystone.compat.VersionHooks.codec(id);
        return fabric; // a converted Fabric mod's payload type (null: unknown, vanilla discards it)
    }

    /** The per-mod {@link Networking}. */
    static Networking forMod(String modId) {
        return new Networking() {
            @SuppressWarnings("unchecked")
            @Override public <P> void register(String name, Class<P> type, Direction direction, PacketCodec<P> codec, BiConsumer<P, Player> handler) {
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(modId, name);
                Channel c = new Channel(id, type, direction, (PacketCodec<Object>) codec, (BiConsumer<Object, Player>) handler);
                if (CHANNELS.putIfAbsent(id, c) != null) throw new IllegalStateException("Packet channel " + id + " registered twice");
                if (BY_TYPE.putIfAbsent(type, c) != null) throw new IllegalStateException("Packet class " + type.getName() + " already has a channel");
            }
            @Override public <P> void sendToServer(P packet) {
                Channel c = channel(packet, Direction.TO_SERVER);
                ClientNetBridge.send(new KeystonePayload(c.id(), encode(c, packet)));
            }
            @Override public <P> void sendTo(Player player, P packet) {
                Channel c = channel(packet, Direction.TO_CLIENT);
                ServerPlayer sp = ((Wrappers.PlayerW) player).mc();
                if (sp.connection != null) sp.connection.send(new ClientboundCustomPayloadPacket(new KeystonePayload(c.id(), encode(c, packet))));
            }
        };
    }

    private static Channel channel(Object packet, Networking.Direction dir) {
        Channel c = BY_TYPE.get(packet.getClass());
        if (c == null) throw new IllegalArgumentException("No channel registered for " + packet.getClass().getName());
        if (c.dir() != dir) throw new IllegalArgumentException(c.id() + " is a " + c.dir() + " packet");
        return c;
    }

    static byte[] encode(Channel c, Object packet) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        c.codec().encode(packet, new Buf(buf));
        byte[] b = new byte[buf.readableBytes()];
        buf.readBytes(b);
        return b;
    }

    static Object decode(Channel c, byte[] data) {
        return c.codec().decode(new Buf(new FriendlyByteBuf(Unpooled.wrappedBuffer(data))));
    }

    /** PacketBuffer over a FriendlyByteBuf. */
    record Buf(FriendlyByteBuf b) implements PacketBuffer {
        public void writeInt(int v) { b.writeVarInt(v); }
        public void writeLong(long v) { b.writeLong(v); }
        public void writeDouble(double v) { b.writeDouble(v); }
        public void writeString(String v) { b.writeUtf(v); }
        public void writeBoolean(boolean v) { b.writeBoolean(v); }
        public int readInt() { return b.readVarInt(); }
        public long readLong() { return b.readLong(); }
        public double readDouble() { return b.readDouble(); }
        public String readString() { return b.readUtf(); }
        public boolean readBoolean() { return b.readBoolean(); }
    }

    // ---- server side ----

    /** Mixin: a Keystone payload reached the server. @return true if handled */
    public static boolean onServerPayload(ServerPlayer player, Object payload) {
        if (!(payload instanceof KeystonePayload p)) return false;
        MinecraftServer server = player.level().getServer();
        server.execute(() -> {
            if (p.id().equals(HELLO)) { onClientHello(player, p.data()); return; }
            if (p.id().equals(CONFIG_CHANGE)) { Sync1211.onConfigChange(player, p.data()); return; }
            Channel c = CHANNELS.get(p.id());
            if (c == null || c.dir() != Networking.Direction.TO_SERVER) { LOG.warn("Dropped packet {} from {}", p.id(), player.getGameProfile().getName()); return; }
            try { c.handler().accept(decode(c, p.data()), new Wrappers.PlayerW(player)); }
            catch (RuntimeException e) { LOG.error("Packet {} from {} failed", p.id(), player.getGameProfile().getName(), e); }
        });
        return true;
    }

    /** Mixin: a player finished joining; start the handshake. */
    public static void onPlayerJoin(ServerPlayer player) {
        PENDING.put(player.getUUID(), player.level().getServer().getTickCount() + HANDSHAKE_TICKS);
        player.connection.send(new ClientboundCustomPayloadPacket(new KeystonePayload(HELLO, writeModList())));
    }

    /** Called every server tick: players who never answered have a vanilla (or broken) client. */
    static void tick(MinecraftServer server) {
        if (PENDING.isEmpty()) return;
        int now = server.getTickCount();
        for (Iterator<Map.Entry<UUID, Integer>> it = PENDING.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Integer> e = it.next();
            if (now < e.getValue()) continue;
            it.remove();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null) continue;
            LOG.warn("{} did not answer the Keystone handshake (vanilla client?); disconnecting", p.getGameProfile().getName());
            p.connection.disconnect(Component.literal(noKeystoneMessage()));
        }
    }

    static String noKeystoneMessage() {
        StringBuilder b = new StringBuilder("This server needs Keystone " + KeystoneLoader.VERSION + " and these mods:\n");
        for (ModManifest m : required()) b.append("\n").append(m.name()).append(" (").append(m.id()).append(") ").append(m.version());
        return b.append("\n\nInstall Keystone with the same mods, then join again.").toString();
    }

    private static void onClientHello(ServerPlayer player, byte[] data) {
        PENDING.remove(player.getUUID());
        Map<String, String> theirs = readModList(data);
        String problem = compare(theirs, "Your game", "the server");
        if (problem != null) {
            LOG.warn("Refusing {}: mod mismatch {}", player.getGameProfile().getName(), theirs);
            player.connection.disconnect(Component.literal(problem));
        } else {
            HANDSHAKES_PASSED.incrementAndGet();
            Sync1211.sendJoin(player);
            LOG.info("{} passed the Keystone handshake ({} mod(s))", player.getGameProfile().getName(), theirs.size());
        }
    }

    /** Mods that must match on both sides: everything not marked server-only or client-only. */
    static List<ModManifest> required() {
        List<ModManifest> r = new ArrayList<>();
        for (ModDiscovery.Candidate c : KeystoneLoader.mods()) if ("both".equals(c.manifest().side())) r.add(c.manifest());
        return r;
    }

    static byte[] writeModList() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeUtf(KeystoneLoader.VERSION);
        List<ModManifest> req = required();
        buf.writeVarInt(req.size());
        for (ModManifest m : req) { buf.writeUtf(m.id()); buf.writeUtf(m.version()); buf.writeUtf(m.name()); }
        byte[] b = new byte[buf.readableBytes()];
        buf.readBytes(b);
        return b;
    }

    /** @return mod id to "version\tname" */
    static Map<String, String> readModList(byte[] data) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
        buf.readUtf();
        int n = buf.readVarInt();
        Map<String, String> r = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) { String id = buf.readUtf(), v = buf.readUtf(), name = buf.readUtf(); r.put(id, v + "\t" + name); }
        return r;
    }

    /**
     * @param theirs the other side's list
     * @param us how to name the side receiving the message
     * @param them how to name the other side
     * @return a player-facing message, or null when the lists match
     */
    static String compare(Map<String, String> theirs, String us, String them) {
        List<String> missing = new ArrayList<>(), wrong = new ArrayList<>(), extra = new ArrayList<>();
        Set<String> ours = new HashSet<>();
        for (ModManifest m : required()) {
            ours.add(m.id());
            String t = theirs.get(m.id());
            if (t == null) missing.add(m.name() + " (" + m.id() + ") " + m.version());
            else if (!t.split("\t")[0].equals(m.version())) wrong.add(m.name() + ": " + them + " has " + m.version() + ", you have " + t.split("\t")[0]);
        }
        for (Map.Entry<String, String> e : theirs.entrySet())
            if (!ours.contains(e.getKey())) extra.add(e.getValue().split("\t", 2)[1] + " (" + e.getKey() + ") " + e.getValue().split("\t")[0]);
        if (missing.isEmpty() && wrong.isEmpty() && extra.isEmpty()) return null;
        StringBuilder b = new StringBuilder("Mod mismatch with " + them + " (Keystone)\n");
        if (!missing.isEmpty()) b.append("\nMissing from ").append(us.toLowerCase(Locale.ROOT)).append(":\n").append(String.join("\n", missing)).append('\n');
        if (!wrong.isEmpty()) b.append("\nDifferent versions:\n").append(String.join("\n", wrong)).append('\n');
        if (!extra.isEmpty()) b.append("\nNot on ").append(them).append(" (remove them to join):\n").append(String.join("\n", extra)).append('\n');
        return b.toString();
    }
}
