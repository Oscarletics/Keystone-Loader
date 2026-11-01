package net.neoforged.neoforge.registries;

import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/** Posted on each mod bus once per registry, after that mod's DeferredRegisters ran (Keystone order: vanilla registries, then mod ones). */
public class RegisterEvent extends net.neoforged.bus.api.Event implements net.neoforged.fml.event.IModBusEvent {
    @FunctionalInterface public interface RegisterHelper<T> {
        void register(ResourceLocation id, T value);
        default void register(ResourceKey<T> key, T value) { register(key.location(), value); }
    }
    private final ResourceKey<? extends Registry<?>> key;
    private final Registry<?> registry;
    public RegisterEvent(ResourceKey<? extends Registry<?>> key, Registry<?> registry) { this.key = key; this.registry = registry; }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T> void register(ResourceKey<? extends Registry<T>> k, ResourceLocation id, Supplier<T> value) {
        if (!k.equals(key)) return;
        if (((Registry) registry).containsKey(id)) { dev.keystone.loader.KeystoneLoader.log("Compat: " + id + " is already registered in " + key.location() + "; keeping the first"); return; }
        T v = value.get();
        net.minecraft.core.Holder.Reference h = Registry.registerForHolder((Registry) registry, id, v);
        if (!h.isBound()) h.bindValue(v);
    }
    public <T> void register(ResourceKey<? extends Registry<T>> k, Consumer<RegisterHelper<T>> c) {
        if (k.equals(key)) c.accept((id, v) -> register(k, id, () -> v));
    }
    public ResourceKey<? extends Registry<?>> getRegistryKey() { return key; }
    public Registry<?> getRegistry() { return registry; }
    @SuppressWarnings("unchecked")
    public <T> Registry<T> getRegistry(ResourceKey<? extends Registry<T>> k) { return k.equals(key) ? (Registry<T>) registry : null; }
}
