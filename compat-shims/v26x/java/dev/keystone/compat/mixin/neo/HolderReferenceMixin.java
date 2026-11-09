package dev.keystone.compat.mixin.neo;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * NeoForge's DeferredHolder is a separate Holder object for a registry entry. Vanilla stores whatever holder it is
 * given (effect maps, attribute maps, components), so a DeferredHolder and the registry's Holder.Reference for the same
 * key must be equal and hash alike, in both directions, or lookups across a save/load miss.
 */
@Mixin(Holder.Reference.class)
public abstract class HolderReferenceMixin<T> {
    @Shadow private ResourceKey<T> key;

    @Override
    public int hashCode() {
        ResourceKey<T> k = this.key;
        return k != null ? k.hashCode() : System.identityHashCode(this);
    }

    @Override
    public boolean equals(Object o) {
        if (o == (Object) this) return true;
        return o instanceof DeferredHolder<?, ?> d && this.key != null && this.key.equals(d.getKey());
    }
}
