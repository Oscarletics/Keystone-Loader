package dev.keystone.compat.neoforge;

import io.netty.buffer.Unpooled;
import java.util.function.Consumer;
import net.minecraft.network.*;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
/** Carries the extra data of Player.openMenu(provider, writer) to the client just before the menu opens. */
public final class MenuData {
    public record Payload(byte[] data) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("keystone", "menu_data"));
        public static final StreamCodec<FriendlyByteBuf, Payload> CODEC = ByteBufCodecs.BYTE_ARRAY.map(Payload::new, Payload::data).cast();
        public Type<Payload> type() { return TYPE; }
    }
    private static volatile byte[] pending;
    private MenuData() {}
    public static void register() { NeoNet.toClient(Payload.TYPE, Payload.CODEC, (p, ctx) -> pending = p.data()); }
    public static void send(ServerPlayer p, Consumer<RegistryFriendlyByteBuf> writer) {
        RegistryFriendlyByteBuf b = new RegistryFriendlyByteBuf(Unpooled.buffer(), p.registryAccess());
        writer.accept(b);
        byte[] d = new byte[b.readableBytes()]; b.readBytes(d);
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new Payload(d));
    }
    public static RegistryFriendlyByteBuf take(Player p) {
        byte[] d = pending; pending = null;
        return d == null ? null : new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(d), p.registryAccess());
    }
}
