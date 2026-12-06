package dev.keystone.adapter.v26;

import dev.keystone.loader.config.ConfigRegistry;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Config and saved-data packets for 26.x. */
final class Sync26 {
    private Sync26() {}

    static void install() {
        ConfigRegistry.setBroadcaster(modId -> sendConfigToAll(null));
    }

    static boolean canEditConfig(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        return player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER) || (server != null && server.isSingleplayer());
    }

    static void sendJoin(ServerPlayer player) {
        sendConfig(player, null);
        sendData(player);
    }

    static void sendConfig(ServerPlayer player, String modId) {
        if (player.connection == null) return;
        player.connection.send(new ClientboundCustomPayloadPacket(new KeystonePayload(Net26.CONFIG_SYNC, ConfigRegistry.encodeSync(modId))));
    }

    static volatile MinecraftServer server;

    static void sendConfigToAll(String modId) {
        MinecraftServer server = Sync26.server;
        if (server == null) return;
        byte[] data = ConfigRegistry.encodeSync(modId);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.connection != null) p.connection.send(new ClientboundCustomPayloadPacket(new KeystonePayload(Net26.CONFIG_SYNC, data)));
        }
    }

    static void sendOpenConfig(ServerPlayer player, String modId) {
        if (player.connection == null) return;
        try {
            java.io.ByteArrayOutputStream raw = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream out = new java.io.DataOutputStream(raw);
            out.writeUTF(modId);
            out.flush();
            player.connection.send(new ClientboundCustomPayloadPacket(new KeystonePayload(Net26.OPEN_CONFIG, raw.toByteArray())));
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    static void onConfigChange(ServerPlayer player, byte[] data) {
        if (!canEditConfig(player)) {
            Net26.LOG.warn("{} tried to change a synced config without permission", player.getGameProfile().name());
            return;
        }
        ConfigRegistry.applyChange(data);
    }

    static void sendData(ServerPlayer player) {
        if (player.connection == null) return;
        ServerLevel level = player.level();
        String dim = level.dimension().identifier().toString();
        byte[] world = ConfigRegistry.encodeData(WorldData.get(level));
        byte[] pdata = ConfigRegistry.encodeData(((KeystoneDataHolder) player).keystone$data());
        player.connection.send(new ClientboundCustomPayloadPacket(new KeystonePayload(Net26.DATA_SYNC, packData(dim, world, pdata))));
    }

    static void broadcastWorld(ServerLevel level) {
        if (level.getServer() == null) return;
        String dim = level.dimension().identifier().toString();
        byte[] world = ConfigRegistry.encodeData(WorldData.get(level));
        for (ServerPlayer p : level.players()) {
            if (p.connection == null) continue;
            byte[] pdata = ConfigRegistry.encodeData(((KeystoneDataHolder) p).keystone$data());
            p.connection.send(new ClientboundCustomPayloadPacket(new KeystonePayload(Net26.DATA_SYNC, packData(dim, world, pdata))));
        }
    }

    static void sendPlayerData(ServerPlayer player) { sendData(player); }

    static byte[] packData(String dim, byte[] world, byte[] player) {
        try {
            java.io.ByteArrayOutputStream raw = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream out = new java.io.DataOutputStream(raw);
            out.writeUTF(dim);
            out.writeInt(world.length); out.write(world);
            out.writeInt(player.length); out.write(player);
            out.flush();
            return raw.toByteArray();
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    static void applyData(byte[] data) {
        try {
            java.io.DataInputStream in = new java.io.DataInputStream(new java.io.ByteArrayInputStream(data));
            String dim = in.readUTF();
            byte[] world = in.readNBytes(in.readInt());
            byte[] player = in.readNBytes(in.readInt());
            ClientData.apply(dim, ConfigRegistry.decodeData(world), ConfigRegistry.decodeData(player));
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }

}
