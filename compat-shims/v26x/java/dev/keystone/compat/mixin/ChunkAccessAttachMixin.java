package dev.keystone.compat.mixin;

import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
/** NeoForge data attachments on chunks (kept in memory; not saved yet). */
@Mixin(net.minecraft.world.level.chunk.ChunkAccess.class)
abstract class ChunkAccessAttachMixin implements IAttachmentHolder, dev.keystone.compat.neoforge.AttachmentHolderAccess {
    @Unique private dev.keystone.compat.neoforge.Attachments keystone$att;
    public dev.keystone.compat.neoforge.Attachments keystone$attachments() { if (keystone$att == null) keystone$att = new dev.keystone.compat.neoforge.Attachments(this); return keystone$att; }
    public dev.keystone.compat.neoforge.Attachments keystone$attachmentsOrNull() { return keystone$att; }
    public boolean hasAttachments() { return keystone$att != null && keystone$att.any(); }
    public boolean hasData(AttachmentType<?> t) { return keystone$att != null && keystone$att.has(t); }
    public <T> T getData(AttachmentType<T> t) { return keystone$attachments().get(t); }
    public <T> T getExistingDataOrNull(AttachmentType<T> t) { return keystone$att == null ? null : keystone$att.existing(t); }
    public <T> T setData(AttachmentType<T> t, T v) { return keystone$attachments().set(t, v); }
    public <T> T removeData(AttachmentType<T> t) { return keystone$att == null ? null : keystone$att.remove(t); }

}
