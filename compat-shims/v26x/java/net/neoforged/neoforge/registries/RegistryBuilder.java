package net.neoforged.neoforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/**
 * Describes a mod-made registry. Keystone keeps these server-local (not synced to clients); registry callbacks
 * (onAdd/onBake/onClear) are generated stubs (see StubRest).
 */
@dev.keystone.compat.StubRest
public class RegistryBuilder<T> {
    private final ResourceKey<? extends Registry<T>> key;
    private Identifier defaultKey;
    private boolean intrusive;
    public RegistryBuilder(ResourceKey<? extends Registry<T>> key) { this.key = key; }
    public RegistryBuilder<T> defaultKey(Identifier id) { defaultKey = id; return this; }
    public RegistryBuilder<T> defaultKey(ResourceKey<T> k) { defaultKey = k.identifier(); return this; }
    public RegistryBuilder<T> withIntrusiveHolders() { intrusive = true; return this; }
    public RegistryBuilder<T> maxId(int max) { return this; }
    public RegistryBuilder<T> sync(boolean sync) {
        if (sync) dev.keystone.loader.KeystoneLoader.log("Compat: registry " + key.identifier() + " asks to be synced; Keystone keeps mod registries server-local");
        return this;
    }
    public RegistryBuilder<T> disableRegistrationCheck() { return this; }
    public Registry<T> create() { return dev.keystone.compat.neoforge.ModRegistries.create(key, defaultKey, intrusive); }
}
