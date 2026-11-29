package net.neoforged.neoforge.attachment;

import dev.keystone.loader.KeystoneLoader;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.payload.SyncAttachmentsPayload;

/**
 * Keystone's implementation of NeoForge attachment sync over {@code neoforge:sync_attachments}.
 * Incremental updates are sent from {@link IAttachmentHolder#syncData} and from set/remove of a synced type.
 * Initial values for the joining player and their level are sent on login; other holders are synced when
 * they change or when a tracking player is nearby.
 */
public final class AttachmentSync {
    private AttachmentSync() {}

    /** Apply a payload received on the client to the holder named by {@code payload.target()}. */
    public static void handleClient(SyncAttachmentsPayload payload, IPayloadContext context) {
        var player = context.player();
        if (player == null) {
            KeystoneLoader.log("SyncAttachmentsPayload ignored: no client player yet");
            return;
        }
        var level = player.level();
        IAttachmentHolder holder = switch (payload.target()) {
            case SyncAttachmentsPayload.BlockEntityTarget(var pos) -> (IAttachmentHolder) (Object) level.getBlockEntity(pos);
            case SyncAttachmentsPayload.ChunkTarget(var pos) -> (IAttachmentHolder) (Object) level.getChunk(pos.x(), pos.z(), ChunkStatus.FULL, false);
            case SyncAttachmentsPayload.EntityTarget(var entityId) -> (IAttachmentHolder) (Object) level.getEntity(entityId);
            case SyncAttachmentsPayload.LevelTarget() -> (IAttachmentHolder) (Object) level;
            case SyncAttachmentsPayload.SessionTarget() -> {
                KeystoneLoader.log("SyncAttachmentsPayload SessionTarget is not applied (no session holder)");
                yield null;
            }
        };
        if (holder == null) {
            KeystoneLoader.log("Received synced attachments for unknown holder: " + payload.target());
            return;
        }
        receive(holder, player.registryAccess(), payload.types(), payload.syncPayload());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void receive(IAttachmentHolder holder, RegistryAccess registryAccess, List<AttachmentType<?>> types, byte[] bytes) {
        var buf = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(bytes), registryAccess);
        try {
            for (var type : types) {
                AttachmentSyncHandler handler = type.keystone$syncHandler();
                if (handler == null) {
                    throw new IllegalArgumentException("Received synced attachment type without a sync handler: " + type);
                }
                var previous = holder.getExistingDataOrNull(type);
                boolean hasAttachment = buf.readBoolean();
                Object result = hasAttachment ? handler.read(holder, buf, previous) : null;
                apply(holder, type, result);
            }
            KeystoneLoader.log("Applied SyncAttachmentsPayload (" + types.size() + " types) to " + holder.getClass().getSimpleName());
        } catch (RuntimeException e) {
            throw new RuntimeException("Encountered exception when reading synced data attachments: " + types, e);
        } finally {
            buf.release();
        }
    }

    /**
     * Called after an attachment is set, removed, or {@link IAttachmentHolder#syncData} is invoked.
     * No-ops on the client and for types without a sync handler.
     */
    public static void sync(IAttachmentHolder holder, AttachmentType<?> type) {
        if (type.keystone$syncHandler() == null) return;
        if (holder instanceof Entity entity) {
            if (!(entity.level() instanceof ServerLevel serverLevel)) return;
            List<ServerPlayer> players = new ArrayList<>(serverLevel.getChunkSource().chunkMap.getPlayers(entity.chunkPosition(), false));
            if (entity instanceof ServerPlayer self && !players.contains(self)) players.add(self);
            sendUpdate(holder, type, players, false);
        } else if (holder instanceof BlockEntity blockEntity) {
            if (!(blockEntity.getLevel() instanceof ServerLevel serverLevel)) return;
            sendUpdate(holder, type, serverLevel.getChunkSource().chunkMap.getPlayers(ChunkPos.containing(blockEntity.getBlockPos()), false), false);
        } else if (holder instanceof net.minecraft.world.level.chunk.LevelChunk chunk) {
            if (!(chunk.getLevel() instanceof ServerLevel serverLevel)) return;
            sendUpdate(holder, type, serverLevel.getChunkSource().chunkMap.getPlayers(chunk.getPos(), false), false);
        } else if (holder instanceof Level level) {
            if (!(level instanceof ServerLevel serverLevel)) return;
            sendUpdate(holder, type, List.copyOf(serverLevel.players()), false);
        }
    }

    /** Initial sync of the joining player's own attachments and the level's attachments. */
    public static void syncInitialForPlayer(ServerPlayer player) {
        sendInitial((IAttachmentHolder) (Object) player, player);
        if (player.level() instanceof ServerLevel serverLevel) sendInitial((IAttachmentHolder) (Object) serverLevel, player);
    }

    public static void sendInitial(IAttachmentHolder holder, ServerPlayer to) {
        sendUpdate(holder, null, List.of(to), true);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void sendUpdate(IAttachmentHolder holder, AttachmentType<?> only, List<ServerPlayer> players, boolean initial) {
        if (players.isEmpty()) return;
        List<AttachmentType<?>> types = new ArrayList<>();
        if (only != null) {
            if (only.keystone$syncHandler() != null) types.add(only);
        } else if (holder instanceof dev.keystone.compat.neoforge.AttachmentHolderAccess access) {
            var attachments = access.keystone$attachmentsOrNull();
            if (attachments == null || !attachments.any()) return;
            attachments.forEachType(type -> {
                if (type.keystone$syncHandler() != null) types.add(type);
            });
        }
        if (types.isEmpty()) return;

        List<ServerPlayer> recipients = new ArrayList<>();
        RegistryAccess registryAccess = null;
        for (ServerPlayer player : players) {
            boolean want = false;
            for (AttachmentType<?> type : types) {
                AttachmentSyncHandler handler = type.keystone$syncHandler();
                if (handler != null && handler.sendToPlayer(holder, player)) { want = true; break; }
            }
            if (want) {
                recipients.add(player);
                if (registryAccess == null) registryAccess = player.registryAccess();
            }
        }
        if (registryAccess == null || recipients.isEmpty()) return;

        List<AttachmentType<?>> included = new ArrayList<>();
        byte[] data = write(buf -> {
            for (AttachmentType type : types) {
                AttachmentSyncHandler handler = type.keystone$syncHandler();
                if (handler == null) continue;
                Object existing = holder.getExistingDataOrNull(type);
                included.add(type);
                if (existing != null) {
                    buf.writeBoolean(true);
                    handler.write(buf, existing, initial);
                } else {
                    buf.writeBoolean(false);
                }
            }
        }, registryAccess);
        if (included.isEmpty()) return;

        var payload = new SyncAttachmentsPayload(target(holder), included, data);
        for (ServerPlayer player : recipients) PacketDistributor.sendToPlayer(player, payload);
        KeystoneLoader.log((initial ? "Initial " : "") + "SyncAttachmentsPayload (" + included.size() + " types) to "
                + recipients.size() + " player(s) for " + holder.getClass().getSimpleName());
    }

    private static SyncAttachmentsPayload.Target target(IAttachmentHolder holder) {
        if (holder instanceof BlockEntity blockEntity) return new SyncAttachmentsPayload.BlockEntityTarget(blockEntity.getBlockPos());
        if (holder instanceof ChunkAccess chunk) return new SyncAttachmentsPayload.ChunkTarget(chunk.getPos());
        if (holder instanceof Entity entity) return new SyncAttachmentsPayload.EntityTarget(entity.getId());
        if (holder instanceof Level) return new SyncAttachmentsPayload.LevelTarget();
        throw new UnsupportedOperationException("Attachment holder class is not supported: " + holder);
    }


    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void apply(IAttachmentHolder holder, AttachmentType type, Object result) {
        if (holder instanceof dev.keystone.compat.neoforge.AttachmentHolderAccess access) {
            var attachments = access.keystone$attachments();
            if (result == null) attachments.remove(type, false);
            else attachments.set(type, result, false);
            return;
        }
        if (result == null) holder.removeData(type);
        else holder.setData(type, result);
    }

    private static byte[] write(Consumer<RegistryFriendlyByteBuf> writer, RegistryAccess registryAccess) {
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), registryAccess);
        try {
            writer.accept(buf);
            byte[] out = new byte[buf.readableBytes()];
            buf.readBytes(out);
            return out;
        } finally {
            buf.release();
        }
    }
}
