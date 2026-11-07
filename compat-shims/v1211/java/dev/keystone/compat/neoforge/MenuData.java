package dev.keystone.compat.neoforge;

import io.netty.buffer.Unpooled;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;

/**
 * NeoForge's Player.openMenu(provider, extraData): like NeoForge, the server replaces vanilla's open-screen packet with
 * one payload carrying window id, menu type, title AND the extra data, so the data travels with the open itself (same
 * connection, same order) on integrated and dedicated servers alike. The client builds the menu while handling that
 * payload; IContainerFactory reads the data only within that call.
 */
public final class MenuData {
    public record OpenMenu(int windowId, MenuType<?> menuType, Component title, byte[] data) implements CustomPacketPayload {
        public static final Type<OpenMenu> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("keystone", "open_menu"));
        private static final StreamCodec<RegistryFriendlyByteBuf, MenuType<?>> MENU = ByteBufCodecs.registry(Registries.MENU);
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenMenu> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.windowId); MENU.encode(b, p.menuType); ComponentSerialization.TRUSTED_STREAM_CODEC.encode(b, p.title); b.writeByteArray(p.data);
        }, b -> new OpenMenu(b.readVarInt(), MENU.decode(b), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(b), b.readByteArray()));
        public Type<OpenMenu> type() { return TYPE; }
    }

    /** Server thread: the extra-data writer of the openMenu call in progress. */
    private static final ThreadLocal<Consumer<RegistryFriendlyByteBuf>> WRITER = new ThreadLocal<>();
    /** Client thread: the extra data of the menu being created. */
    private static final ThreadLocal<RegistryFriendlyByteBuf> DATA = new ThreadLocal<>();
    private MenuData() {}

    public static void register() { NeoNet.toClient(OpenMenu.TYPE, OpenMenu.CODEC, (p, ctx) -> Client.open(p)); }

    public static java.util.OptionalInt open(ServerPlayer p, net.minecraft.world.MenuProvider provider, Consumer<RegistryFriendlyByteBuf> writer) {
        WRITER.set(writer);
        try { return p.openMenu(provider); } finally { WRITER.remove(); }
    }

    /** Called instead of sending vanilla's open-screen packet; false = send it as usual. */
    public static boolean sendOpen(ServerPlayer p, ClientboundOpenScreenPacket packet) {
        Consumer<RegistryFriendlyByteBuf> w = WRITER.get();
        if (w == null) return false;
        RegistryFriendlyByteBuf b = new RegistryFriendlyByteBuf(Unpooled.buffer(), p.registryAccess());
        try {
            w.accept(b);
            byte[] d = new byte[b.readableBytes()]; b.readBytes(d);
            net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new OpenMenu(packet.getContainerId(), packet.getType(), packet.getTitle(), d));
        } finally { b.release(); }
        return true;
    }

    /** The extra data for IContainerFactory.create(windowId, inv), or null outside an extra-data open (as in NeoForge). */
    public static RegistryFriendlyByteBuf take(Player p) { return DATA.get(); }

    static final class Client {
        @SuppressWarnings({"unchecked", "rawtypes"}) static void open(OpenMenu p) {
            Minecraft mc = Minecraft.getInstance();
            RegistryFriendlyByteBuf b = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(p.data()), mc.player.registryAccess());
            DATA.set(b);
            try { net.minecraft.client.gui.screens.MenuScreens.create((MenuType) p.menuType(), mc, p.windowId(), p.title()); }
            finally { DATA.remove(); b.release(); }
        }
    }
}
