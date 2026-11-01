package dev.keystone.adapter.v26;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** A Keystone custom payload on the wire: channel id + raw bytes (decoded by the mod's codec on the game thread). */
public record KeystonePayload(Identifier id, byte[] data) implements CustomPacketPayload {
    /** Max bytes per packet (vanilla's custom payload limit is 1 MiB). */
    public static final int MAX = 1 << 20;

    @Override public Type<KeystonePayload> type() { return new Type<>(id); }

    /** @param id channel @return codec that writes/reads the remaining bytes */
    static <B extends ByteBuf> StreamCodec<B, KeystonePayload> codec(Identifier id) {
        return StreamCodec.of(
                (buf, p) -> buf.writeBytes(p.data()),
                buf -> {
                    int n = buf.readableBytes();
                    if (n > MAX) throw new IllegalArgumentException("Keystone payload " + id + " too large: " + n);
                    byte[] b = new byte[n];
                    buf.readBytes(b);
                    return new KeystonePayload(id, b);
                });
    }
}
