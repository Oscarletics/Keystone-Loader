package dev.keystone.compat.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
/** NeoForge data attachments on entities, saved under "neoforge:attachments". */
@Mixin(Entity.class)
abstract class EntityAttachMixin implements IAttachmentHolder, dev.keystone.compat.neoforge.PersistentDataHolder {
    @org.spongepowered.asm.mixin.Unique private CompoundTag keystone$persistent;
    public CompoundTag keystone$persistentData() { if (keystone$persistent == null) keystone$persistent = new CompoundTag(); return keystone$persistent; }
    @org.spongepowered.asm.mixin.Unique private dev.keystone.compat.neoforge.Attachments keystone$att;
    public dev.keystone.compat.neoforge.Attachments keystone$attachments() { if (keystone$att == null) keystone$att = new dev.keystone.compat.neoforge.Attachments(this); return keystone$att; }
    public boolean hasAttachments() { return keystone$att != null && keystone$att.any(); }
    public boolean hasData(net.neoforged.neoforge.attachment.AttachmentType<?> t) { return keystone$att != null && keystone$att.has(t); }
    public <T> T getData(net.neoforged.neoforge.attachment.AttachmentType<T> t) { return keystone$attachments().get(t); }
    public <T> java.util.Optional<T> getExistingData(net.neoforged.neoforge.attachment.AttachmentType<T> t) { return keystone$att == null ? java.util.Optional.empty() : keystone$att.existing(t); }
    public <T> T setData(net.neoforged.neoforge.attachment.AttachmentType<T> t, T v) { return keystone$attachments().set(t, v); }
    public <T> T removeData(net.neoforged.neoforge.attachment.AttachmentType<T> t) { return keystone$att == null ? null : keystone$att.remove(t); }
    @Inject(method = "saveWithoutId", at = @At("RETURN"))
    private void keystone$save(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
        if (keystone$persistent != null) tag.put("NeoForgeData", keystone$persistent.copy());
        if (keystone$att == null) return;
        CompoundTag t = keystone$att.save(((Entity) (Object) this).registryAccess());
        if (t != null) tag.put("neoforge:attachments", t);
    }
    @Inject(method = "load", at = @At("RETURN"))
    private void keystone$load(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("NeoForgeData")) keystone$persistent = tag.getCompound("NeoForgeData");
        if (tag.contains("neoforge:attachments")) keystone$attachments().load(tag.getCompound("neoforge:attachments"), ((Entity) (Object) this).registryAccess());
    }
}
