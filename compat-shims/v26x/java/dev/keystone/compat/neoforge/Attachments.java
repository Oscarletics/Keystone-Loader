package dev.keystone.compat.neoforge;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentCopyHandler;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Per-holder attachment storage used by the attachment mixins (26.x: saved through ValueInput/ValueOutput). */
public final class Attachments {
    public static final String KEY = "neoforge:attachments";
    private final IAttachmentHolder owner;
    private Map<AttachmentType<?>, Object> data;
    public Attachments(IAttachmentHolder owner) { this.owner = owner; }

    public boolean any() { return data != null && !data.isEmpty(); }
    public boolean has(AttachmentType<?> t) { return data != null && data.containsKey(t); }
    @SuppressWarnings("unchecked") public <T> T get(AttachmentType<T> t) {
        if (data == null) data = new IdentityHashMap<>();
        Object v = data.get(t);
        if (v == null) { v = t.keystone$default(owner); data.put(t, v); }
        return (T) v;
    }
    @SuppressWarnings("unchecked") public <T> T existing(AttachmentType<T> t) { return data == null ? null : (T) data.get(t); }
    @SuppressWarnings("unchecked") public <T> T set(AttachmentType<T> t, T v) { return set(t, v, true); }
    @SuppressWarnings("unchecked") public <T> T set(AttachmentType<T> t, T v, boolean sync) {
        if (v == null) throw new NullPointerException("Attachment value must not be null (use removeData)");
        if (data == null) data = new IdentityHashMap<>();
        T prev = (T) data.put(t, v);
        if (sync) net.neoforged.neoforge.attachment.AttachmentSync.sync(owner, t);
        return prev;
    }
    @SuppressWarnings("unchecked") public <T> T remove(AttachmentType<T> t) { return remove(t, true); }
    @SuppressWarnings("unchecked") public <T> T remove(AttachmentType<T> t, boolean sync) {
        T prev = data == null ? null : (T) data.remove(t);
        if (sync && prev != null) net.neoforged.neoforge.attachment.AttachmentSync.sync(owner, t);
        return prev;
    }
    public void forEachType(java.util.function.Consumer<AttachmentType<?>> c) {
        if (data != null) data.keySet().forEach(c);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void save(ValueOutput parent) {
        if (!any()) return;
        ValueOutput out = parent.child(KEY);
        for (Map.Entry<AttachmentType<?>, Object> e : data.entrySet()) {
            IAttachmentSerializer s = e.getKey().keystone$serializer();
            Identifier id = registryId(e.getKey());
            if (s == null || id == null) continue;
            String k = id.toString();
            try { if (!s.write(e.getValue(), out.child(k))) out.discard(k); }
            catch (RuntimeException x) { out.discard(k); dev.keystone.loader.KeystoneLoader.logError("Could not save attachment " + id + ": " + x); }
        }
        if (out.isEmpty()) parent.discard(KEY);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void load(ValueInput parent) {
        ValueInput in = parent.child(KEY).orElse(null);
        if (in == null) return;
        for (Object o : NeoForgeRegistries.ATTACHMENT_TYPES) {
            if (!(o instanceof AttachmentType<?> t) || t.keystone$serializer() == null) continue;
            Identifier id = registryId(t);
            ValueInput c = id == null ? null : in.child(id.toString()).orElse(null);
            if (c == null) continue;
            try { Object v = ((IAttachmentSerializer) t.keystone$serializer()).read(owner, c); if (v != null) set((AttachmentType) t, v, false); }
            catch (RuntimeException x) { dev.keystone.loader.KeystoneLoader.logError("Could not load attachment " + id + ": " + x); }
        }
    }

    /** Copies onto {@code to}: everything when {@code all} (player returning from the End), else only copyOnDeath types. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void copy(IAttachmentHolder fromHolder, Attachments from, Attachments to, HolderLookup.Provider p, boolean all) {
        if (from == null || !from.any()) return;
        for (Map.Entry<AttachmentType<?>, Object> e : from.data.entrySet()) {
            AttachmentType t = e.getKey();
            if (!all && !t.keystone$copyOnDeath()) continue;
            IAttachmentCopyHandler h = t.keystone$copyHandler();
            if (h == null) continue;
            try { Object v = h.copy(e.getValue(), to.owner, p); if (v != null) to.set(t, v, false); }
            catch (RuntimeException x) { dev.keystone.loader.KeystoneLoader.logError("Could not copy attachment " + registryId(t) + ": " + x); }
        }
    }

    /** The default copy: write with the serializer, read back for the new holder. */
    public static <T> T copyVia(IAttachmentSerializer<T> s, T value, IAttachmentHolder holder, HolderLookup.Provider p) {
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, p);
        if (!s.write(value, out)) return null;
        return s.read(holder, TagValueInput.create(ProblemReporter.DISCARDING, p, out.buildResult()));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Identifier registryId(AttachmentType<?> t) { return ((net.minecraft.core.Registry) NeoForgeRegistries.ATTACHMENT_TYPES).getKey(t); }
}
