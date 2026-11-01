package net.minecraftforge.event.entity.player;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingEvent;
public class PlayerEvent extends LivingEvent {
    private final Player player;
    public PlayerEvent(Player p) { super(p); player = p; }
    @Override public Player getEntity() { return player; }
    public static class PlayerLoggedInEvent extends PlayerEvent { public PlayerLoggedInEvent(Player p) { super(p); } }
    public static class PlayerLoggedOutEvent extends PlayerEvent { public PlayerLoggedOutEvent(Player p) { super(p); } }
    /** Not fired by Keystone yet. */
    public static class PlayerRespawnEvent extends PlayerEvent { private final boolean end; public PlayerRespawnEvent(Player p, boolean end) { super(p); this.end = end; } public boolean isEndConquered() { return end; } }
    /** Not fired by Keystone yet. */
    public static class PlayerChangedDimensionEvent extends PlayerEvent {
        private final ResourceKey<Level> from, to;
        public PlayerChangedDimensionEvent(Player p, ResourceKey<Level> from, ResourceKey<Level> to) { super(p); this.from = from; this.to = to; }
        public ResourceKey<Level> getFrom() { return from; } public ResourceKey<Level> getTo() { return to; }
    }
    /** Not fired by Keystone yet. */
    public static class Clone extends PlayerEvent {
        private final Player original; private final boolean death;
        public Clone(Player p, Player original, boolean death) { super(p); this.original = original; this.death = death; }
        public Player getOriginal() { return original; } public boolean isWasDeath() { return death; }
    }
}
