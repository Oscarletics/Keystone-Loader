package dev.keystone.adapter.v1201;

import dev.keystone.api.Identifier;
import dev.keystone.api.entity.Player;
import dev.keystone.api.item.ItemStack;
import dev.keystone.api.network.Networking;
import dev.keystone.api.text.Text;
import dev.keystone.api.world.World;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;

import java.util.Map;
import java.util.UUID;

/** Client half of {@link Net1201}. Only loaded on the game client. */
public final class ClientNet1201 {
    /** Handshakes this client answered (a dedicated server only reports success on its side). */
    static final java.util.concurrent.atomic.AtomicInteger ANSWERED = new java.util.concurrent.atomic.AtomicInteger();

    private ClientNet1201() {}

    static void send(KeystonePayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) { Net1201.LOG.warn("sendToServer({}) while not connected; dropped", p.id()); return; }
        mc.getConnection().send(new ServerboundCustomPayloadPacket(p.id(), p.buf()));
    }

    /** Mixin: a payload reached the client. @return true if handled */
    public static boolean onClientPayload(Object payload) {
        if (!(payload instanceof KeystonePayload p)) return false;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (p.id().equals(Net1201.HELLO)) { onServerHello(mc, p.data()); return; }
            if (p.id().equals(Net1201.OPEN_SCREEN)) { ClientMenus.handleOpen(p.data()); return; }
            if (p.id().equals(Net1201.CONFIG_SYNC)) { dev.keystone.loader.config.ConfigRegistry.applySync(p.data()); return; }
            if (p.id().equals(Net1201.DATA_SYNC)) { Sync1201.applyData(p.data()); return; }
            if (p.id().equals(Net1201.OPEN_CONFIG)) { openConfig(p.data()); return; }
            Net1201.Channel c = Net1201.CHANNELS.get(p.id());
            if (c == null || c.dir() != Networking.Direction.TO_CLIENT || mc.player == null) { Net1201.LOG.warn("Dropped packet {} from the server", p.id()); return; }
            try { c.handler().accept(Net1201.decode(c, p.data()), new LocalPlayerW(mc.player)); }
            catch (RuntimeException e) { Net1201.LOG.error("Packet {} from the server failed", p.id(), e); }
        });
        return true;
    }

    private static void onServerHello(Minecraft mc, byte[] data) {
        Map<String, String> server = Net1201.readModList(data);
        ANSWERED.incrementAndGet();
        Net1201.LOG.info("Server runs Keystone with {} mod(s); answering handshake", server.size());
        send(new KeystonePayload(Net1201.HELLO, Net1201.writeModList())); // the server decides and explains any mismatch
    }

    private static void openConfig(byte[] data) {
        try {
            String id = new java.io.DataInputStream(new java.io.ByteArrayInputStream(data)).readUTF();
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new ConfigScreen(mc.screen, id));
        } catch (java.io.IOException e) { Net1201.LOG.error("open_config packet", e); }
    }

    public static void onDisconnect() {
        dev.keystone.loader.config.ConfigRegistry.clearRemotes();
        ClientData.clear();
    }

    /** The local player on the client. World access and give() are server-side operations. */
    record LocalPlayerW(LocalPlayer mc) implements Player {
        public UUID uuid() { return mc.getUUID(); }
        public World world() { return mc.level() instanceof net.minecraft.client.multiplayer.ClientLevel cl ? new ClientWorldW(cl) : null; }
        public double x() { return mc.getX(); }
        public double y() { return mc.getY(); }
        public double z() { return mc.getZ(); }
        public String name() { return mc.getGameProfile().getName(); }
        public void sendMessage(Text m) { mc.sendSystemMessage(Wrappers.text(m)); }
        public void give(ItemStack s) { throw new UnsupportedOperationException("give() runs on the server"); }
        public boolean sneaking() { return mc.isShiftKeyDown(); }
        public dev.keystone.api.block.PersistentData data() { return ClientData.PLAYER; }
        public float yaw() { return mc.getYRot(); }
        public float pitch() { return mc.getXRot(); }
        public void push(double x, double y, double z) { mc.push(x, y, z); }
    }

    record ClientWorldW(net.minecraft.client.multiplayer.ClientLevel mc) implements World {
        public dev.keystone.api.Identifier dimension() {
            return Wrappers.id(mc.dimension().location());
        }
        public boolean isClient() { return true; }
        public dev.keystone.api.block.BlockState getBlock(dev.keystone.api.world.BlockPos p) {
            return new Wrappers.StateW(mc.getBlockState(new net.minecraft.core.BlockPos(p.x(), p.y(), p.z())));
        }
        public boolean setBlock(dev.keystone.api.world.BlockPos p, dev.keystone.api.block.BlockState s) { return false; }
        public boolean isLoaded(dev.keystone.api.world.BlockPos p) {
            return mc.isLoaded(new net.minecraft.core.BlockPos(p.x(), p.y(), p.z()));
        }
        public long time() { return mc.getGameTime(); }
        public int minY() { return mc.getMinBuildHeight(); }
        public int maxY() { return mc.getMaxBuildHeight(); }
        public dev.keystone.api.block.BlockEntity getBlockEntity(dev.keystone.api.world.BlockPos p) { return null; }
        public dev.keystone.api.block.PersistentData data() { return ClientData.WORLD; }
    }
}

