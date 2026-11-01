package net.fabricmc.fabric.api.networking.v1;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;

/** Buffer helpers. */
public final class PacketByteBufs {
    private PacketByteBufs() {}
    public static FriendlyByteBuf create() { return new FriendlyByteBuf(Unpooled.buffer()); }
    public static FriendlyByteBuf empty() { return new FriendlyByteBuf(Unpooled.EMPTY_BUFFER); }
    public static FriendlyByteBuf copy(ByteBuf buf) { return new FriendlyByteBuf(buf.copy()); }
    public static FriendlyByteBuf duplicate(ByteBuf buf) { return new FriendlyByteBuf(buf.duplicate()); }
    public static FriendlyByteBuf slice(ByteBuf buf) { return new FriendlyByteBuf(buf.slice()); }
    public static FriendlyByteBuf retainedSlice(ByteBuf buf) { return new FriendlyByteBuf(buf.retainedSlice()); }
}
