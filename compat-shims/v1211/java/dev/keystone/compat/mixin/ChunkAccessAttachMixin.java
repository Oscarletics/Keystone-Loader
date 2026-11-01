package dev.keystone.compat.mixin;

import net.minecraft.world.level.chunk.ChunkAccess;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.spongepowered.asm.mixin.Mixin;
/** NeoForge data attachments on ChunkAccess (kept in memory; not saved yet). */
@Mixin(ChunkAccess.class)
abstract class ChunkAccessAttachMixin implements IAttachmentHolder {
    @org.spongepowered.asm.mixin.Unique private dev.keystone.compat.neoforge.Attachments keystone$att;
    public dev.keystone.compat.neoforge.Attachments keystone$attachments() { if (keystone$att == null) keystone$att = new dev.keystone.compat.neoforge.Attachments(this); return keystone$att; }
    public boolean hasAttachments() { return keystone$att != null && keystone$att.any(); }
    public boolean hasData(net.neoforged.neoforge.attachment.AttachmentType<?> t) { return keystone$att != null && keystone$att.has(t); }
    public <T> T getData(net.neoforged.neoforge.attachment.AttachmentType<T> t) { return keystone$attachments().get(t); }
    public <T> java.util.Optional<T> getExistingData(net.neoforged.neoforge.attachment.AttachmentType<T> t) { return keystone$att == null ? java.util.Optional.empty() : keystone$att.existing(t); }
    public <T> T setData(net.neoforged.neoforge.attachment.AttachmentType<T> t, T v) { return keystone$attachments().set(t, v); }
    public <T> T removeData(net.neoforged.neoforge.attachment.AttachmentType<T> t) { return keystone$att == null ? null : keystone$att.remove(t); }
}
