package net.neoforged.neoforge.event;

import java.util.Map;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.neoforged.neoforge.common.conditions.ICondition;

/** Fired on the game bus while the server collects its data reload listeners (start-up and /reload); mods add theirs. */
@dev.keystone.compat.StubRest
public class AddServerReloadListenersEvent extends SortedReloadListenerEvent {
    private final ReloadableServerResources serverResources;

    public AddServerReloadListenersEvent(ReloadableServerResources serverResources, Map<?, PreparableReloadListener> retainedListeners) {
        this.serverResources = serverResources;
    }

    public ReloadableServerResources getServerResources() { return serverResources; }
    public ICondition.IContext getConditionContext() { return ICondition.IContext.EMPTY; }
}
