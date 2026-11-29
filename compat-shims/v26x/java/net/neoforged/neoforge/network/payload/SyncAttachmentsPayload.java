package net.neoforged.neoforge.network.payload;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Syncs data attachments from the server to a client (NeoForge {@code neoforge:sync_attachments}).
 * Types are written by registry id ({@code neoforge:attachment_types}) so they can be decoded without a
 * network-synced attachment-type registry.
 */
public record SyncAttachmentsPayload(
        Target target,
        List<AttachmentType<?>> types,
        byte[] syncPayload)
        implements CustomPacketPayload {
    public static final Type<SyncAttachmentsPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(NeoForgeMod.MOD_ID, "sync_attachments"));

    private static final StreamCodec<RegistryFriendlyByteBuf, AttachmentType<?>> ATTACHMENT_TYPE_CODEC = StreamCodec.of(
            (buf, type) -> {
                Identifier id = NeoForgeRegistries.ATTACHMENT_TYPES.getKey(type);
                if (id == null) throw new IllegalArgumentException("Unregistered attachment type: " + type);
                buf.writeIdentifier(id);
            },
            buf -> {
                Identifier id = buf.readIdentifier();
                AttachmentType<?> type = NeoForgeRegistries.ATTACHMENT_TYPES.getValue(id);
                if (type == null) throw new IllegalArgumentException("Unknown attachment type: " + id);
                return type;
            });

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncAttachmentsPayload> STREAM_CODEC = StreamCodec.composite(
            Target.STREAM_CODEC,
            SyncAttachmentsPayload::target,
            ATTACHMENT_TYPE_CODEC.apply(ByteBufCodecs.list()),
            SyncAttachmentsPayload::types,
            NeoForgeStreamCodecs.UNBOUNDED_BYTE_ARRAY,
            SyncAttachmentsPayload::syncPayload,
            SyncAttachmentsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public sealed interface Target {
        StreamCodec<RegistryFriendlyByteBuf, Target> STREAM_CODEC = StreamCodec.of(
                (buf, target) -> {
                    switch (target) {
                        case BlockEntityTarget(var pos) -> {
                            buf.writeByte(0);
                            buf.writeBlockPos(pos);
                        }
                        case ChunkTarget(var pos) -> {
                            buf.writeByte(1);
                            buf.writeChunkPos(pos);
                        }
                        case EntityTarget(var entityId) -> {
                            buf.writeByte(2);
                            buf.writeVarInt(entityId);
                        }
                        case LevelTarget() -> buf.writeByte(3);
                        case SessionTarget() -> buf.writeByte(4);
                    }
                },
                buf -> {
                    int kind = buf.readByte();
                    return switch (kind) {
                        case 0 -> new BlockEntityTarget(buf.readBlockPos());
                        case 1 -> new ChunkTarget(buf.readChunkPos());
                        case 2 -> new EntityTarget(buf.readVarInt());
                        case 3 -> new LevelTarget();
                        case 4 -> new SessionTarget();
                        default -> throw new IllegalArgumentException("Unknown target type: " + kind);
                    };
                });
    }

    public record BlockEntityTarget(BlockPos pos) implements Target {}
    public record ChunkTarget(ChunkPos pos) implements Target {}
    public record EntityTarget(int entity) implements Target {}
    public record LevelTarget() implements Target {}
    public record SessionTarget() implements Target {}
}
