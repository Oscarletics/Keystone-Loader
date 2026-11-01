package dev.keystone.api.network;

/**
 * Encodes and decodes a packet.
 * @param <P> packet type
 */
public interface PacketCodec<P> {
    /**
     * @param packet packet
     * @param buf output
     */ void encode(P packet, PacketBuffer buf);
    /**
     * @param buf input
     * @return packet
     */ P decode(PacketBuffer buf);
}
