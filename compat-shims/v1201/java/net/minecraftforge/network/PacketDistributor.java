package net.minecraftforge.network;

import java.util.function.Supplier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
/** Targets for SimpleChannel.send. */
public class PacketDistributor<T> {
    public static final PacketDistributor<ServerPlayer> PLAYER = new PacketDistributor<>(0);
    public static final PacketDistributor<Void> ALL = new PacketDistributor<>(1);
    public static final PacketDistributor<Void> SERVER = new PacketDistributor<>(2);
    public static final PacketDistributor<ResourceKey<Level>> DIMENSION = new PacketDistributor<>(3);
    public static final PacketDistributor<Entity> TRACKING_ENTITY = new PacketDistributor<>(4);
    public static final PacketDistributor<Entity> TRACKING_ENTITY_AND_SELF = new PacketDistributor<>(5);
    public static final PacketDistributor<LevelChunk> TRACKING_CHUNK = new PacketDistributor<>(6);
    public final int kind;
    private PacketDistributor(int k) { kind = k; }
    public PacketTarget with(Supplier<T> s) { return new PacketTarget(this, s.get()); }
    public PacketTarget noArg() { return new PacketTarget(this, null); }
    public static final class PacketTarget { public final PacketDistributor<?> d; public final Object arg; PacketTarget(PacketDistributor<?> d, Object a) { this.d = d; arg = a; } }
}
