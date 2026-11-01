package net.neoforged.neoforge.event.tick;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
/** Fired for server players by Keystone (from the level tick). */
public abstract class PlayerTickEvent extends PlayerEvent {
    protected PlayerTickEvent(Player p) { super(p); }
    public static class Pre extends PlayerTickEvent { public Pre(Player p) { super(p); } }
    public static class Post extends PlayerTickEvent { public Post(Player p) { super(p); } }
}
