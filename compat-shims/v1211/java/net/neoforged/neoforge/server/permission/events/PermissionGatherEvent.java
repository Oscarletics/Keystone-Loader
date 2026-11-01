package net.neoforged.neoforge.server.permission.events;

import java.util.*;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;

public abstract class PermissionGatherEvent extends net.neoforged.bus.api.Event {
    public PermissionGatherEvent() {}
    public static class Nodes extends PermissionGatherEvent {
        private final Set<PermissionNode<?>> nodes = new LinkedHashSet<>();
        public Nodes() {}
        public Collection<PermissionNode<?>> getNodes() { return Collections.unmodifiableCollection(nodes); }
        public void addNodes(PermissionNode<?>... n) { nodes.addAll(Arrays.asList(n)); }
        public void addNodes(Iterable<PermissionNode<?>> n) { for (PermissionNode<?> x : n) nodes.add(x); }
    }
}
