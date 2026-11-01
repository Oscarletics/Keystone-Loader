package net.neoforged.neoforge.event.entity.player;

import net.minecraft.world.entity.player.Player;
/** Not fired by Keystone yet. */
public abstract class PlayerXpEvent extends PlayerEvent {
    protected PlayerXpEvent(Player p) { super(p); }
    public static class XpChange extends PlayerXpEvent implements net.neoforged.bus.api.ICancellableEvent { private int amount; public XpChange(Player p, int a) { super(p); amount = a; } public int getAmount() { return amount; } public void setAmount(int a) { amount = a; } }
    public static class LevelChange extends PlayerXpEvent implements net.neoforged.bus.api.ICancellableEvent { private int levels; public LevelChange(Player p, int l) { super(p); levels = l; } public int getLevels() { return levels; } public void setLevels(int l) { levels = l; } }
    public static class PickupXp extends PlayerXpEvent implements net.neoforged.bus.api.ICancellableEvent { private final net.minecraft.world.entity.ExperienceOrb orb; public PickupXp(Player p, net.minecraft.world.entity.ExperienceOrb o) { super(p); orb = o; } public net.minecraft.world.entity.ExperienceOrb getOrb() { return orb; } }
}
