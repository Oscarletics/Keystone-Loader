package net.neoforged.neoforge.attachment;

import com.mojang.serialization.MapCodec;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.util.ValueIOSerializable;

/**
 * Data attached to entities, block entities, levels and chunks; saved with entities and block entities.
 * Keystone's implementation of NeoForge 26.x's attachment API (synced types are sent with SyncAttachmentsPayload).
 */
public final class AttachmentType<T> {
    final Function<IAttachmentHolder, T> defaultValueSupplier;
    final IAttachmentSerializer<T> serializer;
    final boolean copyOnDeath;
    final IAttachmentCopyHandler<T> copyHandler;
    AttachmentSyncHandler<T> syncHandler;

    private AttachmentType(Builder<T> b) {
        defaultValueSupplier = b.def; serializer = b.ser; copyOnDeath = b.copyOnDeath; syncHandler = b.sync;
        copyHandler = b.copy != null ? b.copy : b.ser == null ? null : (v, holder, p) -> dev.keystone.compat.neoforge.Attachments.copyVia(b.ser, v, holder, p);
    }

    public static <T> Builder<T> builder(Supplier<T> s) { return new Builder<>(h -> s.get()); }
    public static <T> Builder<T> builder(Function<IAttachmentHolder, T> f) { return new Builder<>(f); }
    public static <T extends ValueIOSerializable> Builder<T> serializable(Supplier<T> s) { return serializable(h -> s.get()); }
    public static <T extends ValueIOSerializable> Builder<T> serializable(Function<IAttachmentHolder, T> f) {
        return new Builder<>(f).serialize(new IAttachmentSerializer<T>() {
            public T read(IAttachmentHolder h, ValueInput in) { T t = f.apply(h); t.deserialize(in); return t; }
            public boolean write(T a, ValueOutput out) { a.serialize(out); return true; }
        });
    }

    public T keystone$default(IAttachmentHolder h) { return defaultValueSupplier.apply(h); }
    public IAttachmentSerializer<T> keystone$serializer() { return serializer; }
    public boolean keystone$copyOnDeath() { return copyOnDeath; }
    public IAttachmentCopyHandler<T> keystone$copyHandler() { return copyHandler; }
    public AttachmentSyncHandler<T> keystone$syncHandler() { return syncHandler; }

    public static class Builder<T> {
        final Function<IAttachmentHolder, T> def;
        IAttachmentSerializer<T> ser;
        boolean copyOnDeath;
        IAttachmentCopyHandler<T> copy;
        AttachmentSyncHandler<T> sync;
        Builder(Function<IAttachmentHolder, T> d) { def = d; }
        public Builder<T> serialize(IAttachmentSerializer<T> s) { ser = s; return this; }
        public Builder<T> serialize(MapCodec<T> c) { return serialize(c, t -> true); }
        public Builder<T> serialize(MapCodec<T> c, Predicate<? super T> shouldSerialize) {
            return serialize(new IAttachmentSerializer<T>() {
                public T read(IAttachmentHolder h, ValueInput in) { return in.read(c).orElseGet(() -> def.apply(h)); }
                public boolean write(T a, ValueOutput out) { if (!shouldSerialize.test(a)) return false; out.store(c, a); return true; }
            });
        }
        public Builder<T> copyOnDeath() { copyOnDeath = true; return this; }
        public Builder<T> copyHandler(IAttachmentCopyHandler<T> h) { copy = h; return this; }
        public Builder<T> sync(AttachmentSyncHandler<T> h) { sync = h; return this; }
        public Builder<T> sync(StreamCodec<? super RegistryFriendlyByteBuf, T> c) {
            return sync(new AttachmentSyncHandler<T>() {
                public void write(RegistryFriendlyByteBuf buf, T attachment, boolean initialSync) { c.encode(buf, attachment); }
                public T read(IAttachmentHolder holder, RegistryFriendlyByteBuf buf, T previous) { return c.decode(buf); }
            });
        }
        public Builder<T> sync(BiPredicate<IAttachmentHolder, ServerPlayer> to, StreamCodec<? super RegistryFriendlyByteBuf, T> c) {
            return sync(new AttachmentSyncHandler<T>() {
                public boolean sendToPlayer(IAttachmentHolder holder, ServerPlayer player) { return to.test(holder, player); }
                public void write(RegistryFriendlyByteBuf buf, T attachment, boolean initialSync) { c.encode(buf, attachment); }
                public T read(IAttachmentHolder holder, RegistryFriendlyByteBuf buf, T previous) { return c.decode(buf); }
            });
        }
        public AttachmentType<T> build() { return new AttachmentType<>(this); }
    }
}
