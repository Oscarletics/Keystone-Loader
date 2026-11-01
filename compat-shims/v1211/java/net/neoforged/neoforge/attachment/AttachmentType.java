package net.neoforged.neoforge.attachment;

import com.mojang.serialization.Codec;
import java.util.function.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.neoforged.neoforge.common.util.INBTSerializable;
/** Data attached to entities, block entities, levels and chunks (saved for entities and block entities). */
public final class AttachmentType<T> {
    final Function<IAttachmentHolder, T> defaultValueSupplier;
    final IAttachmentSerializer<?, T> serializer;
    final boolean copyOnDeath;
    final IAttachmentCopyHandler<T> copyHandler;
    private AttachmentType(Builder<T> b) { defaultValueSupplier = b.def; serializer = b.ser; copyOnDeath = b.copyOnDeath; copyHandler = b.copy; }
    public static <T> Builder<T> builder(Supplier<T> s) { return new Builder<>(h -> s.get()); }
    public static <T> Builder<T> builder(Function<IAttachmentHolder, T> f) { return new Builder<>(f); }
    public static <S extends Tag, T extends INBTSerializable<S>> Builder<T> serializable(Supplier<T> s) { return serializable(h -> s.get()); }
    @SuppressWarnings("unchecked")
    public static <S extends Tag, T extends INBTSerializable<S>> Builder<T> serializable(Function<IAttachmentHolder, T> f) {
        return new Builder<>(f).serialize(new IAttachmentSerializer<S, T>() {
            public T read(IAttachmentHolder h, S tag, HolderLookup.Provider p) { T t = f.apply(h); t.deserializeNBT(p, tag); return t; }
            public S write(T a, HolderLookup.Provider p) { return a.serializeNBT(p); }
        });
    }
    public T keystone$default(IAttachmentHolder h) { return defaultValueSupplier.apply(h); }
    public IAttachmentSerializer<?, T> keystone$serializer() { return serializer; }
    public boolean keystone$copyOnDeath() { return copyOnDeath; }
    public static class Builder<T> {
        final Function<IAttachmentHolder, T> def; IAttachmentSerializer<?, T> ser; boolean copyOnDeath; IAttachmentCopyHandler<T> copy;
        Builder(Function<IAttachmentHolder, T> d) { def = d; }
        public Builder<T> serialize(IAttachmentSerializer<?, T> s) { ser = s; return this; }
        public Builder<T> serialize(Codec<T> c) { return serialize(c, t -> true); }
        public Builder<T> serialize(Codec<T> c, Predicate<? super T> shouldSerialize) {
            return serialize(new IAttachmentSerializer<Tag, T>() {
                public T read(IAttachmentHolder h, Tag tag, HolderLookup.Provider p) { return c.parse(p.createSerializationContext(NbtOps.INSTANCE), tag).getOrThrow(); }
                public Tag write(T a, HolderLookup.Provider p) { return shouldSerialize.test(a) ? c.encodeStart(p.createSerializationContext(NbtOps.INSTANCE), a).getOrThrow() : null; }
            });
        }
        public Builder<T> copyOnDeath() { copyOnDeath = true; return this; }
        public Builder<T> copyHandler(IAttachmentCopyHandler<T> h) { copy = h; return this; }
        public AttachmentType<T> build() { return new AttachmentType<>(this); }
    }
}
