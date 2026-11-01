package net.minecraftforge.event.entity.player;

import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.Cancelable;
/** Not fired by Keystone yet (listeners are accepted). */
public class PlayerXpEvent extends PlayerEvent {
    public PlayerXpEvent(Player p) { super(p); }
    @Cancelable public static class PickupXp extends PlayerXpEvent { private final ExperienceOrb orb; public PickupXp(Player p, ExperienceOrb o) { super(p); orb = o; } public ExperienceOrb getOrb() { return orb; } }
}
