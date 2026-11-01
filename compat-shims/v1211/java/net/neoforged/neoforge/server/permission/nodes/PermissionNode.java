package net.neoforged.neoforge.server.permission.nodes;

import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class PermissionNode<T> {
    @FunctionalInterface public interface PermissionResolver<T> { T resolve(ServerPlayer player, UUID id, PermissionDynamicContext<?>... context); }
    private final String name; private final PermissionType<T> type; private final PermissionResolver<T> resolver; private final PermissionDynamicContextKey<?>[] dynamics;
    private Component readable, description;
    public PermissionNode(ResourceLocation id, PermissionType<T> type, PermissionResolver<T> resolver, PermissionDynamicContextKey... dynamics) { this(id.getNamespace(), id.getPath(), type, resolver, dynamics); }
    public PermissionNode(String modid, String name, PermissionType<T> type, PermissionResolver<T> resolver, PermissionDynamicContextKey... dynamics) {
        this.name = modid + "." + name; this.type = type; this.resolver = resolver; this.dynamics = dynamics;
    }
    public PermissionNode setInformation(Component readable, Component description) { this.readable = readable; this.description = description; return this; }
    public String getNodeName() { return name; }
    public PermissionType<T> getType() { return type; }
    public PermissionDynamicContextKey<?>[] getDynamics() { return dynamics; }
    public PermissionResolver<T> getDefaultResolver() { return resolver; }
    public Component getReadableName() { return readable; }
    public Component getDescription() { return description; }
    @Override public boolean equals(Object o) { return o instanceof PermissionNode<?> n && n.name.equals(name) && n.type.equals(type); }
    @Override public int hashCode() { return name.hashCode() * 31 + type.hashCode(); }
}
