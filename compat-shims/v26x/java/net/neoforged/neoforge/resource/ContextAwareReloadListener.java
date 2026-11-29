package net.neoforged.neoforge.resource;

import net.minecraft.core.HolderLookup;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.neoforged.neoforge.common.conditions.ICondition;

/** NeoForge's base for reload listeners that read registries or conditions while applying data (context set before each reload). */
@dev.keystone.compat.StubRest
public abstract class ContextAwareReloadListener implements PreparableReloadListener {
    public ContextAwareReloadListener() {}
    public void injectContext(ICondition.IContext context, HolderLookup.Provider registries) { dev.keystone.compat.neoforge.ReloadContext.inject(this, context, registries); }
    protected final ICondition.IContext getContext() { return dev.keystone.compat.neoforge.ReloadContext.context(this); }
    protected final HolderLookup.Provider getRegistryLookup() { return dev.keystone.compat.neoforge.ReloadContext.registries(this); }
}
