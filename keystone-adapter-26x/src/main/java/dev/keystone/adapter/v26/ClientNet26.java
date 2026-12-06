package dev.keystone.adapter.v26;

import dev.keystone.api.Identifier;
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
            if (p.id().equals(Net26.CONFIG_SYNC)) { dev.keystone.loader.config.ConfigRegistry.applySync(p.data()); return; }
            if (p.id().equals(Net26.DATA_SYNC)) { Sync26.applyData(p.data()); return; }
            if (p.id().equals(Net26.OPEN_CONFIG)) { openConfig(p.data()); return; }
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

    private static void openConfig(byte[] data) {
        try {
            String id = new java.io.DataInputStream(new java.io.ByteArrayInputStream(data)).readUTF();
            Minecraft mc = Minecraft.getInstance();
            ClientGui.setScreen(mc, new ConfigScreen(ClientGui.screen(mc), id));
        } catch (java.io.IOException e) { Net26.LOG.error("open_config packet", e); }
    }

    public static void onDisconnect() {
        dev.keystone.loader.config.ConfigRegistry.clearRemotes();
        ClientData.clear();
    }

    /** The local player on the client. */
    record LocalPlayerW(LocalPlayer mc) implements Player {
        public UUID uuid() { return mc.getUUID(); }
        public World world() { return mc.level() instanceof net.minecraft.client.multiplayer.ClientLevel cl ? new ClientWorldW(cl) : null; }
        public double x() { return mc.getX(); }
        public double y() { return mc.getY(); }
        public double z() { return mc.getZ(); }
        public String name() { return mc.getGameProfile().name(); }
        public void sendMessage(Text m) { mc.sendSystemMessage(Wrappers.text(m)); }
        public void give(ItemStack s) { throw new UnsupportedOperationException("give() runs on the server"); }
        public boolean sneaking() { return mc.isShiftKeyDown(); }
        public dev.keystone.api.block.PersistentData data() { return ClientData.PLAYER; }
        public Identifier typeId() { return Identifier.of("minecraft", "player"); }
        public float yaw() { return mc.getYRot(); }
        public float pitch() { return mc.getXRot(); }
        public void push(double x, double y, double z) { mc.push(x, y, z); }
    }

    record ClientWorldW(net.minecraft.client.multiplayer.ClientLevel mc) implements World {
        public Identifier dimension() {
            try {
                Object key = mc.dimension();
                Object id = key.getClass().getMethod("identifier").invoke(key);
                if (id instanceof net.minecraft.resources.Identifier i) return Wrappers.id(i);
            } catch (Exception ignored) {}
            return Identifier.parse(ClientData.dimension.isEmpty() ? "minecraft:overworld" : ClientData.dimension);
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
        public int minY() { return mc.getMinY(); }
        public int maxY() { return mc.getMaxY(); }
        public dev.keystone.api.block.BlockEntity getBlockEntity(dev.keystone.api.world.BlockPos p) { return null; }
        public dev.keystone.api.block.PersistentData data() { return ClientData.WORLD; }
    }
}

