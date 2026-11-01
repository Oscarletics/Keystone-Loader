package net.neoforged.neoforge.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import dev.keystone.compat.neoforge.NeoNet;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
public final class PacketDistributor {
    private PacketDistributor() {}
    public static void sendToServer(CustomPacketPayload p, CustomPacketPayload... more) { NeoNet.sendToServer(p); for (CustomPacketPayload m : more) NeoNet.sendToServer(m); }
    public static void sendToPlayer(ServerPlayer pl, CustomPacketPayload p, CustomPacketPayload... more) { ServerPlayNetworking.send(pl, p); for (CustomPacketPayload m : more) ServerPlayNetworking.send(pl, m); }
    public static void sendToPlayersInDimension(ServerLevel l, CustomPacketPayload p, CustomPacketPayload... more) { for (ServerPlayer pl : l.players()) sendToPlayer(pl, p, more); }
    public static void sendToPlayersNear(ServerLevel l, ServerPlayer exclude, double x, double y, double z, double r, CustomPacketPayload p, CustomPacketPayload... more) {
        for (ServerPlayer pl : l.players()) if (pl != exclude && pl.distanceToSqr(x, y, z) <= r * r) sendToPlayer(pl, p, more);
    }
    public static void sendToAllPlayers(CustomPacketPayload p, CustomPacketPayload... more) { net.minecraft.server.MinecraftServer s = dev.keystone.compat.GameHooks.server(); if (s != null) for (ServerPlayer pl : s.getPlayerList().getPlayers()) sendToPlayer(pl, p, more); }
    public static void sendToPlayersTrackingEntity(Entity e, CustomPacketPayload p, CustomPacketPayload... more) {
        if (e.level() instanceof ServerLevel l) for (ServerPlayer pl : l.getChunkSource().chunkMap.getPlayers(e.chunkPosition(), false)) if (pl != e) sendToPlayer(pl, p, more);
    }
    public static void sendToPlayersTrackingEntityAndSelf(Entity e, CustomPacketPayload p, CustomPacketPayload... more) { sendToPlayersTrackingEntity(e, p, more); if (e instanceof ServerPlayer sp) sendToPlayer(sp, p, more); }
    public static void sendToPlayersTrackingChunk(ServerLevel l, ChunkPos c, CustomPacketPayload p, CustomPacketPayload... more) { for (ServerPlayer pl : l.getChunkSource().chunkMap.getPlayers(c, false)) sendToPlayer(pl, p, more); }
}
