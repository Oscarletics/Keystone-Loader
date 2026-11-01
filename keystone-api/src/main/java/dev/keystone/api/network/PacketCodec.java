package dev.keystone.api.network;

import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Turns a packet object into bytes and back.
 * @param <P> packet type
 */
public interface PacketCodec<P> {
    /**
     * @param packet packet
     * @param buf output
     */
    void encode(P packet, PacketBuffer buf);

    /**
     * @param buf input
     * @return packet
     */
    P decode(PacketBuffer buf);

    /**
     * @param encoder writes the packet
     * @param decoder reads it back
     * @param <P> packet type
     * @return codec
     */
    static <P> PacketCodec<P> of(BiConsumer<P, PacketBuffer> encoder, Function<PacketBuffer, P> decoder) {
        return new PacketCodec<P>() {
            @Override public void encode(P packet, PacketBuffer buf) { encoder.accept(packet, buf); }
            @Override public P decode(PacketBuffer buf) { return decoder.apply(buf); }
        };
    }
}
