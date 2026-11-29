package net.neoforged.neoforge.registries;

import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

/**
 * NeoForge 26.x DeferredHolder: a registry entry filled in when Keystone registers the mod's DeferredRegisters. As in
 * NeoForge 26.x it is a {@link Holder.Reference} (vanilla's Holder is sealed), so vanilla codecs and casts accept it;
 * every query is answered by the registry's own reference once it exists.
 */
public class DeferredHolder<R, T extends R> extends Holder.Reference<R> implements Supplier<T> {
    private Holder<R> holder;

    public static <R, T extends R> DeferredHolder<R, T> create(ResourceKey<? extends Registry<R>> reg, Identifier id) { return create(ResourceKey.create(reg, id)); }
    public static <R, T extends R> DeferredHolder<R, T> create(Identifier reg, Identifier id) { return create(ResourceKey.create(ResourceKey.<R>createRegistryKey(reg), id)); }
    public static <R, T extends R> DeferredHolder<R, T> create(ResourceKey<R> key) { return new DeferredHolder<>(key); }

    protected DeferredHolder(ResourceKey<R> key) { super(Holder.Reference.Type.STAND_ALONE, null, key, null); }

    private Registry<R> registry() { return dev.keystone.compat.neoforge.ModRegistries.get(ResourceKey.<R>createRegistryKey(key().registry())); }

    /** The registry's reference, once the entry is registered (null before). */
    private Holder<R> delegateOrNull() {
        if (holder == null) {
            Optional<Holder.Reference<R>> h = registry().get(key());
            if (h.isPresent()) holder = h.get();
        }
        return holder;
    }

    private Holder<R> delegate() {
        Holder<R> h = delegateOrNull();
        if (h == null) throw new IllegalStateException("Registry entry not present: " + key().identifier());
        return h;
    }

    @SuppressWarnings("unchecked")
    @Override public T value() {
        Holder<R> h = delegate();
        if (h.isBound()) return (T) h.value();
        // registered but not bound yet (vanilla binds values when the registry freezes)
        R v = registry().getValue(key());
        if (v == null) throw new IllegalStateException("Registry entry not present: " + key().identifier());
        return (T) v;
    }
    @Override public T get() { return value(); }
    public Optional<T> asOptional() { return isBound() ? Optional.of(get()) : Optional.empty(); }
    public HolderLookup.RegistryLookup<R> unwrapLookup() { return null; }
    protected final void bind(boolean throwOnMissing) { if (throwOnMissing) delegate(); else delegateOrNull(); }
    public Identifier getId() { return key().identifier(); }
    public ResourceKey<R> getKey() { return key(); }
    @Override public boolean isBound() {
        Holder<R> h = delegateOrNull();
        return h != null ? h.isBound() || registry().containsKey(key()) : false;
    }
    @Override public boolean areComponentsBound() { Holder<R> h = delegateOrNull(); return h instanceof Holder.Reference<R> r && r.areComponentsBound(); }
    @Override public DataComponentMap components() { return delegate().components(); }
    @Override public boolean is(TagKey<R> tag) { Holder<R> h = delegateOrNull(); return h != null && h.is(tag); }
    @Override public boolean is(Holder<R> h) { return h.is(key()); }
    @Override public Stream<TagKey<R>> tags() { Holder<R> h = delegateOrNull(); return h != null ? h.tags() : Stream.empty(); }
    @Override public boolean canSerializeIn(HolderOwner<R> owner) { Holder<R> h = delegateOrNull(); return h == null || h.canSerializeIn(owner); }
    public Holder<R> getDelegate() { Holder<R> h = delegateOrNull(); return h != null ? h : this; }
    @Override public boolean equals(Object o) { return this == o || o instanceof Holder<?> h && h.kind() == Holder.Kind.REFERENCE && h.unwrapKey().map(key()::equals).orElse(false); }
    @Override public int hashCode() { return key().hashCode(); }
    @Override public String toString() { return "DeferredHolder{" + key() + "}"; }
}
