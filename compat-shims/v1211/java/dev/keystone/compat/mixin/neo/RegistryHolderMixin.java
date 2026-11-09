package dev.keystone.compat.mixin.neo;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Registry codecs only accept Holder.Reference; unwrap a DeferredHolder to the registry's reference (as NeoForge does via getDelegate). */
@Mixin(Registry.class)
public interface RegistryHolderMixin<T> {
    @ModifyVariable(method = "safeCastToReference", at = @At("HEAD"), argsOnly = true)
    private Holder<T> keystone$unwrapDeferred(Holder<T> holder) {
        if (!(holder instanceof Holder.Reference) && holder instanceof DeferredHolder<?, ?> d) {
            @SuppressWarnings("unchecked") Holder<T> h = (Holder<T>) d.getDelegate();
            return h;
        }
        return holder;
    }
}
