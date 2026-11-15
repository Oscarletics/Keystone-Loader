package net.neoforged.neoforge.attachment;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/** How an attachment is sent to clients (accepted by Keystone; client sync is not performed yet). */
public interface AttachmentSyncHandler<T> {
    default boolean sendToPlayer(IAttachmentHolder holder, ServerPlayer to) { return true; }
    void write(RegistryFriendlyByteBuf buf, T attachment, boolean initialSync);
    T read(IAttachmentHolder holder, RegistryFriendlyByteBuf buf, T previous);
}
