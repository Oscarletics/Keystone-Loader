package dev.keystone.api.network;

import dev.keystone.api.entity.Player;
import java.util.function.BiConsumer;

/** Skeleton networking API (full design in phase 2). Handlers run on the game thread. */
public interface Networking {
    /** Packet direction. */
    enum Direction { /** */ TO_SERVER, /** */ TO_CLIENT }
    /**
     * @param name packet name in this mod's namespace
     * @param direction direction
     * @param codec codec
     * @param handler receives the packet and the other side's player (the sender on the server; the local player on the client)
     * @param <P> packet type
     */
    <P> void register(String name, Direction direction, PacketCodec<P> codec, BiConsumer<P, Player> handler);
    /**
     * @param packet packet
     * @param <P> type
     */ <P> void sendToServer(P packet);
    /**
     * @param player target
     * @param packet packet
     * @param <P> type
     */ <P> void sendTo(Player player, P packet);
}
