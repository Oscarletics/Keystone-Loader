package dev.keystone.compat.mixin;

import dev.keystone.compat.neoforge.RegistryAliases;
import dev.keystone.compat.neoforge.RegistryIdRemap;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
public abstract class MappedRegistryAliasMixin<T> implements RegistryIdRemap {
    @Shadow @Final private Map<Identifier, Holder.Reference<T>> byLocation;
    @Shadow @Final private ObjectList<Holder.Reference<T>> byId;
    @Shadow @Final private Reference2IntMap<T> toId;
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

    @Override
    public void keystone$applyServerIds(List<Identifier> serverOrder) {
        List<Holder.Reference<T>> next = new java.util.ArrayList<>(serverOrder.size());
        Set<Identifier> used = new HashSet<>();
        for (Identifier id : serverOrder) {
            Holder.Reference<T> holder = id == null ? null : byLocation.get(id);
            next.add(holder);
            if (id != null) used.add(id);
        }
        for (var entry : byLocation.entrySet()) {
            if (!used.contains(entry.getKey())) next.add(entry.getValue());
        }
        byId.clear();
        byId.addAll(next);
        toId.clear();
        for (int i = 0; i < next.size(); i++) {
            Holder.Reference<T> holder = next.get(i);
            if (holder != null && holder.isBound()) toId.put(holder.value(), i);
        }
    }
}
