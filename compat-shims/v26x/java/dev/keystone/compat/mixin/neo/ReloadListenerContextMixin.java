package dev.keystone.compat.mixin.neo;

import net.minecraft.core.HolderLookup;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import org.spongepowered.asm.mixin.Mixin;

/**
 * NeoForge makes vanilla's simple reload listeners context-aware (ContextAwareReloadListener): mod listeners built on
 * them call getRegistryLookup() / getContext() while applying data. Keystone keeps the context per listener (ReloadContext).
 */
@Mixin(SimplePreparableReloadListener.class)
abstract class ReloadListenerContextMixin {
    public void injectContext(net.neoforged.neoforge.common.conditions.ICondition.IContext context, HolderLookup.Provider registries) { dev.keystone.compat.neoforge.ReloadContext.inject(this, context, registries); }
    protected net.neoforged.neoforge.common.conditions.ICondition.IContext getContext() { return dev.keystone.compat.neoforge.ReloadContext.context(this); }
    protected HolderLookup.Provider getRegistryLookup() { return dev.keystone.compat.neoforge.ReloadContext.registries(this); }
}
