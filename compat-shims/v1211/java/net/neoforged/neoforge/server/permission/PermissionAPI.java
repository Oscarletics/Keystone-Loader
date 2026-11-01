package net.neoforged.neoforge.server.permission;

import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.server.permission.nodes.*;

/** Keystone: permissions always resolve through each node's default resolver (no permission-handler plugins). */
public final class PermissionAPI {
    private static final Map<String, PermissionNode<?>> NODES = new LinkedHashMap<>();
    private PermissionAPI() {}
    public static Collection<PermissionNode<?>> getRegisteredNodes() { return Collections.unmodifiableCollection(NODES.values()); }
    public static ResourceLocation getActivePermissionHandler() { return ResourceLocation.fromNamespaceAndPath("neoforge", "default_handler"); }
    public static <T> T getPermission(ServerPlayer p, PermissionNode<T> n, PermissionDynamicContext<?>... c) { return n.getDefaultResolver().resolve(p, p.getUUID(), c); }
    public static <T> T getOfflinePermission(UUID id, PermissionNode<T> n, PermissionDynamicContext<?>... c) { return n.getDefaultResolver().resolve(null, id, c); }
    public static void initializePermissionAPI() {
        var ev = new net.neoforged.neoforge.server.permission.events.PermissionGatherEvent.Nodes();
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(ev);
        NODES.clear();
        for (PermissionNode<?> n : ev.getNodes()) NODES.put(n.getNodeName(), n);
    }
}
