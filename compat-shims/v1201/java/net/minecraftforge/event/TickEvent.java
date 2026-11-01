package net.minecraftforge.event;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.LogicalSide;
/** Tick events with a START/END phase. */
public class TickEvent extends Event {
    public enum Type { LEVEL, PLAYER, CLIENT, SERVER, RENDER }
    public enum Phase { START, END }
    public final Type type; public final LogicalSide side; public final Phase phase;
    public TickEvent(Type type, LogicalSide side, Phase phase) { this.type = type; this.side = side; this.phase = phase; }
    public static class ServerTickEvent extends TickEvent {
        private final java.util.function.BooleanSupplier haveTime; private final MinecraftServer server;
        public ServerTickEvent(Phase p, java.util.function.BooleanSupplier t, MinecraftServer s) { super(Type.SERVER, LogicalSide.SERVER, p); haveTime = t; server = s; }
        public MinecraftServer getServer() { return server; }
        public boolean haveTime() { return haveTime.getAsBoolean(); }
    }
    public static class ClientTickEvent extends TickEvent { public ClientTickEvent(Phase p) { super(Type.CLIENT, LogicalSide.CLIENT, p); } }
    public static class LevelTickEvent extends TickEvent {
        public final Level level; private final java.util.function.BooleanSupplier haveTime;
        public LevelTickEvent(LogicalSide side, Phase p, Level l, java.util.function.BooleanSupplier t) { super(Type.LEVEL, side, p); level = l; haveTime = t; }
        public boolean haveTime() { return haveTime.getAsBoolean(); }
    }
    public static class PlayerTickEvent extends TickEvent {
        public final Player player;
        public PlayerTickEvent(Phase p, Player pl) { super(Type.PLAYER, pl instanceof net.minecraft.server.level.ServerPlayer ? LogicalSide.SERVER : LogicalSide.CLIENT, p); player = pl; }
    }
    /** Not fired by Keystone yet. */
    public static class RenderTickEvent extends TickEvent { public final float renderTickTime; public RenderTickEvent(Phase p, float t) { super(Type.RENDER, LogicalSide.CLIENT, p); renderTickTime = t; } }
}
