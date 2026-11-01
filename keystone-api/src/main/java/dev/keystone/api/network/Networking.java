package dev.keystone.api.network;

import dev.keystone.api.entity.Player;

import java.util.function.BiConsumer;

/**
 * Typed custom packets between client and server. Each packet type gets its own channel,
 * {@code <modid>:<name>}. Register every packet in {@code init} on <em>both</em> sides (the same
 * mod jar runs on client and server), then send instances of the registered class.
 *
 * <pre>{@code
 * record Ping(String msg) {}
 * ctx.network().register("ping", Ping.class, Direction.TO_SERVER,
 *         PacketCodec.of((p, buf) -> buf.writeString(p.msg()), buf -> new Ping(buf.readString())),
 *         (ping, player) -> player.sendMessage(Text.literal("pong")));
 * ctx.network().sendToServer(new Ping("hi"));   // on the client
 * }</pre>
 *
 * Handlers run on the game thread (server thread for {@code TO_SERVER}, render thread for {@code TO_CLIENT}).
 * Players without the mod are refused at login by Keystone's handshake, so a registered channel can be
 * assumed present on the other side.
 */
public interface Networking {
    /** Packet direction. */
    enum Direction {
        /** Client to server; the handler gets the sending player. */ TO_SERVER,
        /** Server to client; the handler gets the local player. */ TO_CLIENT }

    /**
     * @param name packet name in this mod's namespace ({@code [a-z0-9_/.-]+})
     * @param type packet class; {@link #sendToServer}/{@link #sendTo} pick the channel by this class
     * @param direction direction
     * @param codec codec
     * @param handler receives the packet and the other side's player (the sender on the server; the local player on the client)
     * @param <P> packet type
     */
    <P> void register(String name, Class<P> type, Direction direction, PacketCodec<P> codec, BiConsumer<P, Player> handler);

    /**
     * Sends a {@code TO_SERVER} packet from the client. Ignored (with a warning) when not connected.
     * @param packet packet
     * @param <P> type
     */
    <P> void sendToServer(P packet);

    /**
     * Sends a {@code TO_CLIENT} packet to one player (server side).
     * @param player target
     * @param packet packet
     * @param <P> type
     */
    <P> void sendTo(Player player, P packet);
}
