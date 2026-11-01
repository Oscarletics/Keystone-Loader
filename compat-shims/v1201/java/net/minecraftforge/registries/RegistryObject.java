package net.minecraftforge.registries;

import java.util.*;
import java.util.function.*;
import java.util.stream.Stream;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.*;
/** A registry entry filled in when Keystone performs the mod's DeferredRegisters. */
public final class RegistryObject<T> implements Supplier<T> {
    private final ResourceLocation name; private final ResourceKey<? extends Registry<?>> registry; private T value;
    private RegistryObject(ResourceLocation name, ResourceKey<? extends Registry<?>> registry) { this.name = name; this.registry = registry; }
    public static <T, U extends T> RegistryObject<U> create(ResourceLocation name, IForgeRegistry<T> reg) { return new RegistryObject<>(name, reg.getRegistryKey()); }
    public static <T, U extends T> RegistryObject<U> create(ResourceLocation name, ResourceKey<? extends Registry<T>> reg, String ns) { return new RegistryObject<>(name, reg); }
    public static <T, U extends T> RegistryObject<U> create(ResourceLocation name, ResourceLocation reg, String ns) { return new RegistryObject<>(name, ResourceKey.createRegistryKey(reg)); }
    @SuppressWarnings("unchecked") private Registry<Object> reg() { return (Registry<Object>) BuiltInRegistries.REGISTRY.get(registry.location()); }
    @SuppressWarnings("unchecked") public T get() {
        if (value == null) { Registry<Object> r = reg(); if (r == null || !r.containsKey(name)) throw new NullPointerException("Registry Object not present: " + name); value = (T) r.get(name); }
        return value;
    }
    public ResourceLocation getId() { return name; }
    @SuppressWarnings({"unchecked", "rawtypes"}) public ResourceKey<T> getKey() { return ResourceKey.create((ResourceKey) registry, name); }
    public boolean isPresent() { Registry<Object> r = reg(); return r != null && r.containsKey(name); }
    
    @SuppressWarnings({"unchecked", "rawtypes"}) public Optional<Holder<T>> getHolder() { Registry r = reg(); return r == null ? Optional.empty() : (Optional) r.getHolder(getKey()); }
    public Stream<T> stream() { return isPresent() ? Stream.of(get()) : Stream.empty(); }
    public void ifPresent(Consumer<? super T> c) { if (isPresent()) c.accept(get()); }
    public T orElse(T other) { return isPresent() ? get() : other; }
    public <U> Optional<U> map(Function<? super T, ? extends U> f) { return isPresent() ? Optional.ofNullable(f.apply(get())) : Optional.empty(); }
    @Override public boolean equals(Object o) { return o instanceof RegistryObject<?> r && r.name.equals(name) && r.registry.equals(registry); }
    @Override public int hashCode() { return name.hashCode(); }
    @Override public String toString() { return "RegistryObject{" + name + "}"; }
}
