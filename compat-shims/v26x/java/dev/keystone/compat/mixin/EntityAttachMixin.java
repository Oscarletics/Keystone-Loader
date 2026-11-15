package dev.keystone.compat.mixin;

import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
/** NeoForge data attachments on entities, saved under "neoforge:attachments". */
@Mixin(net.minecraft.world.entity.Entity.class)
abstract class EntityAttachMixin implements IAttachmentHolder, dev.keystone.compat.neoforge.AttachmentHolderAccess, dev.keystone.compat.neoforge.PersistentDataHolder {
    /** NeoForge's getPersistentData() tag, saved as "NeoForgeData". */
    @Unique private net.minecraft.nbt.CompoundTag keystone$persistent;
    public net.minecraft.nbt.CompoundTag keystone$persistentData() { if (keystone$persistent == null) keystone$persistent = new net.minecraft.nbt.CompoundTag(); return keystone$persistent; }
    /** NeoForge's Entity.getPersistentData(), on every entity class (mods call it on their own and vanilla subclasses). */
    public net.minecraft.nbt.CompoundTag getPersistentData() { return keystone$persistentData(); }
    @Unique private dev.keystone.compat.neoforge.Attachments keystone$att;
    public dev.keystone.compat.neoforge.Attachments keystone$attachments() { if (keystone$att == null) keystone$att = new dev.keystone.compat.neoforge.Attachments(this); return keystone$att; }
    public dev.keystone.compat.neoforge.Attachments keystone$attachmentsOrNull() { return keystone$att; }
    public boolean hasAttachments() { return keystone$att != null && keystone$att.any(); }
    public boolean hasData(AttachmentType<?> t) { return keystone$att != null && keystone$att.has(t); }
    public <T> T getData(AttachmentType<T> t) { return keystone$attachments().get(t); }
    public <T> T getExistingDataOrNull(AttachmentType<T> t) { return keystone$att == null ? null : keystone$att.existing(t); }
    public <T> T setData(AttachmentType<T> t, T v) { return keystone$attachments().set(t, v); }
    public <T> T removeData(AttachmentType<T> t) { return keystone$att == null ? null : keystone$att.remove(t); }
    @Inject(method = "saveWithoutId", at = @At("RETURN"))
    private void keystone$save(net.minecraft.world.level.storage.ValueOutput out, CallbackInfo ci) {
        if (keystone$att != null) keystone$att.save(out);
        if (keystone$persistent != null) out.store("NeoForgeData", net.minecraft.nbt.CompoundTag.CODEC, keystone$persistent.copy());
    }
    @Inject(method = "load", at = @At("RETURN"))
    private void keystone$load(net.minecraft.world.level.storage.ValueInput in, CallbackInfo ci) {
        if (in.child(dev.keystone.compat.neoforge.Attachments.KEY).isPresent()) keystone$attachments().load(in);
        in.read("NeoForgeData", net.minecraft.nbt.CompoundTag.CODEC).ifPresent(t -> keystone$persistent = t);
    }
}
