package net.neoforged.neoforge.event.entity.player;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
public abstract class PlayerEvent extends LivingEvent {
    protected PlayerEvent(Player p) { super(p); }
    @Override public Player getEntity() { return (Player) super.getEntity(); }
    public static class PlayerLoggedInEvent extends PlayerEvent { public PlayerLoggedInEvent(Player p) { super(p); } }
    public static class PlayerLoggedOutEvent extends PlayerEvent { public PlayerLoggedOutEvent(Player p) { super(p); } }
    /** Not fired by Keystone yet. */
    public static class PlayerRespawnEvent extends PlayerEvent { private final boolean end; public PlayerRespawnEvent(Player p, boolean end) { super(p); this.end = end; } public boolean isEndConquered() { return end; } }
    /** Not fired by Keystone yet. */
    public static class PlayerChangedDimensionEvent extends PlayerEvent {
        private final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> from, to;
        public PlayerChangedDimensionEvent(Player p, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> from, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> to) { super(p); this.from = from; this.to = to; }
        public net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> getFrom() { return from; }
        public net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> getTo() { return to; }
    }
    /** Not fired by Keystone yet. */
//26x    /** Not fired by Keystone yet; mods may construct and post it (Cooking for Blockheads). */
//26x    public static class ItemSmeltedEvent extends PlayerEvent {
//26x        private final net.minecraft.world.item.ItemStack smelting; private final int removed;
//26x        public ItemSmeltedEvent(Player p, net.minecraft.world.item.ItemStack smelting, int removed) { super(p); this.smelting = smelting; this.removed = removed; }
//26x        public net.minecraft.world.item.ItemStack getSmelting() { return smelting; }
//26x        public int getAmountRemoved() { return removed; }
//26x    }
    public static class Clone extends PlayerEvent { private final Player original; private final boolean death; public Clone(Player n, Player o, boolean death) { super(n); original = o; this.death = death; } public Player getOriginal() { return original; } public boolean isWasDeath() { return death; } }
}
