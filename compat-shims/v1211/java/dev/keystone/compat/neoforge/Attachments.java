package dev.keystone.compat.neoforge;

import java.util.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.attachment.*;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
/** Per-holder attachment storage used by the IAttachmentHolder mixins. */
public final class Attachments {
    private final IAttachmentHolder owner;
    private Map<AttachmentType<?>, Object> data;
    public Attachments(IAttachmentHolder owner) { this.owner = owner; }
    public boolean any() { return data != null && !data.isEmpty(); }
    public boolean has(AttachmentType<?> t) { return data != null && data.containsKey(t); }
    @SuppressWarnings("unchecked") public <T> T get(AttachmentType<T> t) {
        if (data == null) data = new IdentityHashMap<>();
        return (T) data.computeIfAbsent(t, k -> t.keystone$default(owner));
    }
    @SuppressWarnings("unchecked") public <T> Optional<T> existing(AttachmentType<T> t) { return data == null ? Optional.empty() : Optional.ofNullable((T) data.get(t)); }
    @SuppressWarnings("unchecked") public <T> T set(AttachmentType<T> t, T v) { if (data == null) data = new IdentityHashMap<>(); return (T) data.put(t, v); }
    @SuppressWarnings("unchecked") public <T> T remove(AttachmentType<T> t) { return data == null ? null : (T) data.remove(t); }
    @SuppressWarnings({"unchecked", "rawtypes"})
    public CompoundTag save(HolderLookup.Provider p) {
        if (!any()) return null;
        CompoundTag out = new CompoundTag();
        for (Map.Entry<AttachmentType<?>, Object> e : data.entrySet()) {
            IAttachmentSerializer s = e.getKey().keystone$serializer();
            ResourceLocation id = NeoForgeRegistries.ATTACHMENT_TYPES.getKey(e.getKey());
            if (s == null || id == null) continue;
            try { Tag t = s.write(e.getValue(), p); if (t != null) out.put(id.toString(), t); }
            catch (RuntimeException x) { dev.keystone.loader.KeystoneLoader.logError("Could not save attachment " + id + ": " + x); }
        }
        return out.isEmpty() ? null : out;
    }
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void load(CompoundTag in, HolderLookup.Provider p) {
        for (String k : in.getAllKeys()) {
            AttachmentType<?> t = NeoForgeRegistries.ATTACHMENT_TYPES.get(ResourceLocation.tryParse(k));
            if (t == null || t.keystone$serializer() == null) continue;
            try { set((AttachmentType) t, ((IAttachmentSerializer) t.keystone$serializer()).read(owner, in.get(k), p)); }
            catch (RuntimeException x) { dev.keystone.loader.KeystoneLoader.logError("Could not load attachment " + k + ": " + x); }
        }
    }
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void copyDeath(Attachments from, HolderLookup.Provider p, boolean death) {
        if (!from.any()) return;
        for (Map.Entry<AttachmentType<?>, Object> e : from.data.entrySet()) {
            if (death && !e.getKey().keystone$copyOnDeath()) continue;
            IAttachmentSerializer s = e.getKey().keystone$serializer();
            if (s == null) continue;
            Tag t = s.write(e.getValue(), p);
            if (t != null) set((AttachmentType) e.getKey(), s.read(owner, t, p));
        }
    }
}
