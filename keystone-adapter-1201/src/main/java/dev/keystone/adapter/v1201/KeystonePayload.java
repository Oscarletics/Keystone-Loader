package dev.keystone.adapter.v1201;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** A Keystone custom payload: channel id + raw bytes (1.20.1 custom payload packets carry an id and a byte buffer). */
public record KeystonePayload(ResourceLocation id, byte[] data) {
    /** Max bytes per packet (vanilla's custom payload limit is 1 MiB). */
    public static final int MAX = 1 << 20;

    /** @return the bytes as a buffer for a vanilla custom payload packet */
    FriendlyByteBuf buf() { return new FriendlyByteBuf(Unpooled.wrappedBuffer(data)); }

    /**
     * Copies a received packet's bytes (the buffer is released once the packet is handled).
     * @param id channel
     * @param buf packet data
     * @return the payload, or null if the id is not one of Keystone's
     */
    public static KeystonePayload read(ResourceLocation id, FriendlyByteBuf buf) {
        if (!id.equals(Net1201.HELLO) && !id.equals(Net1201.OPEN_SCREEN) && !id.equals(Net1201.CONFIG_SYNC) && !id.equals(Net1201.CONFIG_CHANGE) && !id.equals(Net1201.OPEN_CONFIG) && !id.equals(Net1201.DATA_SYNC) && !Net1201.CHANNELS.containsKey(id)) return null;
        int n = buf.readableBytes();
        if (n > MAX) throw new IllegalArgumentException("Keystone payload " + id + " too large: " + n);
        byte[] b = new byte[n];
        buf.getBytes(buf.readerIndex(), b);
        return new KeystonePayload(id, b);
    }
}
