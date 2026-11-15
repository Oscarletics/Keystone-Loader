package dev.keystone.compat.mixin;

import dev.keystone.compat.neoforge.RegistryAliases;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Lookups of an unknown id fall back to a registered NeoForge alias (DeferredRegister/Registry.addAlias). */
@Mixin(MappedRegistry.class)
public abstract class MappedRegistryAliasMixin<T> {
    @Shadow @Final private Map<Identifier, Holder.Reference<T>> byLocation;
    @Shadow public abstract ResourceKey<? extends Registry<T>> key();

    private Identifier keystone$alias(Identifier id) {
        if (id == null || byLocation.containsKey(id) || !RegistryAliases.any(key())) return id;
        return RegistryAliases.resolve(key(), id);
    }

    @SuppressWarnings("unchecked")
    private ResourceKey<T> keystone$alias(ResourceKey<T> k) {
        if (k == null) return null;
        Identifier id = keystone$alias(k.identifier());
        return id == k.identifier() ? k : ResourceKey.create((ResourceKey<? extends Registry<T>>) key(), id);
    }

    @ModifyVariable(method = "get(Lnet/minecraft/resources/Identifier;)Ljava/util/Optional;", at = @At("HEAD"), argsOnly = true)
    private Identifier keystone$get(Identifier id) { return keystone$alias(id); }
    @ModifyVariable(method = "getValue(Lnet/minecraft/resources/Identifier;)Ljava/lang/Object;", at = @At("HEAD"), argsOnly = true)
    private Identifier keystone$getValue(Identifier id) { return keystone$alias(id); }
    @ModifyVariable(method = "containsKey(Lnet/minecraft/resources/Identifier;)Z", at = @At("HEAD"), argsOnly = true)
    private Identifier keystone$contains(Identifier id) { return keystone$alias(id); }
    @ModifyVariable(method = "get(Lnet/minecraft/resources/ResourceKey;)Ljava/util/Optional;", at = @At("HEAD"), argsOnly = true)
    private ResourceKey<T> keystone$getKey(ResourceKey<T> k) { return keystone$alias(k); }
    @ModifyVariable(method = "getValue(Lnet/minecraft/resources/ResourceKey;)Ljava/lang/Object;", at = @At("HEAD"), argsOnly = true)
    private ResourceKey<T> keystone$getValueKey(ResourceKey<T> k) { return keystone$alias(k); }
    @ModifyVariable(method = "containsKey(Lnet/minecraft/resources/ResourceKey;)Z", at = @At("HEAD"), argsOnly = true)
    private ResourceKey<T> keystone$containsKey(ResourceKey<T> k) { return keystone$alias(k); }
}
