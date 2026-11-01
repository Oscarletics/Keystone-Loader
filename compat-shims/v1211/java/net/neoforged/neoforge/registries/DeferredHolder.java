package net.neoforged.neoforge.registries;

import com.mojang.datafixers.util.Either;
import java.util.Optional;
import java.util.function.*;
import java.util.stream.Stream;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.*;
import net.minecraft.tags.TagKey;

/** A registry entry that is filled in when Keystone registers the mod's DeferredRegisters. */
public class DeferredHolder<R, T extends R> implements Holder<R>, Supplier<T> {
    protected final ResourceKey<R> key;
    private Holder<R> holder;
    protected DeferredHolder(ResourceKey<R> key) { this.key = key; }
    public static <R, T extends R> DeferredHolder<R, T> create(ResourceKey<R> key) { return new DeferredHolder<>(key); }
    public static <R, T extends R> DeferredHolder<R, T> create(ResourceKey<? extends Registry<R>> reg, ResourceLocation id) { return create(ResourceKey.create(reg, id)); }

    @SuppressWarnings("unchecked")
    private Holder<R> delegate() {
        if (holder == null) {
            Registry<R> reg = dev.keystone.compat.neoforge.ModRegistries.get(ResourceKey.<R>createRegistryKey(key.registry()));
            holder = reg.getHolder(key).orElseThrow(() -> new IllegalStateException("Registry entry not present: " + key.location()));
        }
        return holder;
    }

    @SuppressWarnings("unchecked") public T get() { return (T) value(); }
    public R value() {
        Holder<R> h = delegate();
        if (h.isBound()) return h.value();
        // registered but not bound yet (vanilla binds values when the registry freezes)
        R v = dev.keystone.compat.neoforge.ModRegistries.get(ResourceKey.<R>createRegistryKey(key.registry())).get(key);
        if (v == null) throw new IllegalStateException("Registry entry not present: " + key.location());
        return v;
    }
    public ResourceLocation getId() { return key.location(); }
    public ResourceKey<R> getKey() { return key; }
    public Optional<T> asOptional() { return isBound() ? Optional.of(get()) : Optional.empty(); }
    public boolean isBound() {
        if (holder != null) return holder.isBound();
        return dev.keystone.compat.neoforge.ModRegistries.get(ResourceKey.<R>createRegistryKey(key.registry())).containsKey(key.location());
    }
    public boolean is(ResourceLocation id) { return id.equals(key.location()); }
    public boolean is(ResourceKey<R> k) { return k == key || k.equals(key); }
    public boolean is(Predicate<ResourceKey<R>> p) { return p.test(key); }
    public boolean is(TagKey<R> tag) { return delegate().is(tag); }
    public boolean is(Holder<R> h) { return h.is(key); }
    public Stream<TagKey<R>> tags() { return delegate().tags(); }
    public Either<ResourceKey<R>, R> unwrap() { return Either.left(key); }
    public Optional<ResourceKey<R>> unwrapKey() { return Optional.of(key); }
    public Kind kind() { return Kind.REFERENCE; }
    public boolean canSerializeIn(HolderOwner<R> owner) { return delegate().canSerializeIn(owner); }
    public Holder<R> getDelegate() { return delegate(); }
    @Override public boolean equals(Object o) { return this == o || o instanceof Holder<?> h && h.unwrapKey().map(key::equals).orElse(false); }
    @Override public int hashCode() { return key.hashCode(); }
    @Override public String toString() { return "DeferredHolder{" + key + "}"; }
}
