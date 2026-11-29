package dev.keystone.compat.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
/** NeoForge data attachments on block entities, saved under "neoforge:attachments". */
@Mixin(BlockEntity.class)
abstract class BlockEntityAttachMixin implements IAttachmentHolder, net.neoforged.neoforge.common.extensions.IBlockEntityExtension {
    /** NeoForge's getPersistentData() tag, saved as "NeoForgeData". */
    @org.spongepowered.asm.mixin.Unique private net.minecraft.nbt.CompoundTag keystone$persistent;
    public net.minecraft.nbt.CompoundTag getPersistentData() { if (keystone$persistent == null) keystone$persistent = new net.minecraft.nbt.CompoundTag(); return keystone$persistent; }
    @org.spongepowered.asm.mixin.Unique private dev.keystone.compat.neoforge.Attachments keystone$att;
    public dev.keystone.compat.neoforge.Attachments keystone$attachments() { if (keystone$att == null) keystone$att = new dev.keystone.compat.neoforge.Attachments(this); return keystone$att; }
    public boolean hasAttachments() { return keystone$att != null && keystone$att.any(); }
    public boolean hasData(net.neoforged.neoforge.attachment.AttachmentType<?> t) { return keystone$att != null && keystone$att.has(t); }
    public <T> T getData(net.neoforged.neoforge.attachment.AttachmentType<T> t) { return keystone$attachments().get(t); }
    public <T> java.util.Optional<T> getExistingData(net.neoforged.neoforge.attachment.AttachmentType<T> t) { return keystone$att == null ? java.util.Optional.empty() : keystone$att.existing(t); }
    public <T> T setData(net.neoforged.neoforge.attachment.AttachmentType<T> t, T v) { return keystone$attachments().set(t, v); }
    public <T> T removeData(net.neoforged.neoforge.attachment.AttachmentType<T> t) { return keystone$att == null ? null : keystone$att.remove(t); }
    @Inject(method = "saveWithoutMetadata", at = @At("RETURN"))
    private void keystone$save(HolderLookup.Provider p, CallbackInfoReturnable<CompoundTag> cir) {
        if (keystone$persistent != null && !keystone$persistent.isEmpty()) cir.getReturnValue().put("NeoForgeData", keystone$persistent.copy());
        if (keystone$att == null) return;
        CompoundTag t = keystone$att.save(p);
        if (t != null) cir.getReturnValue().put("neoforge:attachments", t);
    }
    @Inject(method = "loadWithComponents", at = @At("RETURN"))
    private void keystone$load(CompoundTag tag, HolderLookup.Provider p, CallbackInfo ci) {
        if (tag.contains("neoforge:attachments")) keystone$attachments().load(tag.getCompound("neoforge:attachments"), p);
        if (tag.contains("NeoForgeData", 10)) keystone$persistent = tag.getCompound("NeoForgeData");
    }
}
