package dev.keystone.adapter.v26;

import dev.keystone.api.entity.Player;
import dev.keystone.api.item.ItemStack;
import dev.keystone.api.network.Networking;
import dev.keystone.api.text.Text;
import dev.keystone.api.world.World;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;

import java.util.Map;
import java.util.UUID;

/** Client half of {@link Net26}. Only loaded on the game client. */
public final class ClientNet26 {
    private ClientNet26() {}

    static void send(KeystonePayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) { Net26.LOG.warn("sendToServer({}) while not connected; dropped", p.id()); return; }
        mc.getConnection().send(new ServerboundCustomPayloadPacket(p));
    }

    /** Mixin: a payload reached the client. @return true if handled */
    public static boolean onClientPayload(Object payload) {
        if (!(payload instanceof KeystonePayload p)) return false;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (p.id().equals(Net26.HELLO)) { onServerHello(mc, p.data()); return; }
            if (p.id().equals(Net26.OPEN_SCREEN)) { ClientMenus.handleOpen(p.data()); return; }
            Net26.Channel c = Net26.CHANNELS.get(p.id());
            if (c == null || c.dir() != Networking.Direction.TO_CLIENT || mc.player == null) { Net26.LOG.warn("Dropped packet {} from the server", p.id()); return; }
            try { c.handler().accept(Net26.decode(c, p.data()), new LocalPlayerW(mc.player)); }
            catch (RuntimeException e) { Net26.LOG.error("Packet {} from the server failed", p.id(), e); }
        });
        return true;
    }

    private static void onServerHello(Minecraft mc, byte[] data) {
        Map<String, String> server = Net26.readModList(data);
        Net26.LOG.info("Server runs Keystone with {} mod(s); answering handshake", server.size());
        send(new KeystonePayload(Net26.HELLO, Net26.writeModList())); // the server decides and explains any mismatch
    }

    /** The local player on the client. World access and give() are server-side operations. */
    record LocalPlayerW(LocalPlayer mc) implements Player {
        public UUID uuid() { return mc.getUUID(); }
        public World world() { throw new UnsupportedOperationException("World access from client packet handlers is not supported yet"); }
        public double x() { return mc.getX(); }
        public double y() { return mc.getY(); }
        public double z() { return mc.getZ(); }
        public String name() { return mc.getGameProfile().name(); }
        public void sendMessage(Text m) { mc.sendSystemMessage(Wrappers.text(m)); }
        public void give(ItemStack s) { throw new UnsupportedOperationException("give() runs on the server"); }
        public boolean sneaking() { return mc.isShiftKeyDown(); }
    }
}
