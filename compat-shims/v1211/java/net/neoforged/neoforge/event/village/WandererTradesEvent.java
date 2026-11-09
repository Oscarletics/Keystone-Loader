package net.neoforged.neoforge.event.village;

import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.neoforged.bus.api.Event;

/** Posted once when server data loads, with the wandering trader's mutable generic and rare trade lists. */
public class WandererTradesEvent extends Event {
    protected List<ItemListing> generic;
    protected List<ItemListing> rare;
    private final RegistryAccess registryAccess;
    public WandererTradesEvent(List<ItemListing> generic, List<ItemListing> rare) { this(generic, rare, null); }
    public WandererTradesEvent(List<ItemListing> generic, List<ItemListing> rare, RegistryAccess registryAccess) { this.generic = generic; this.rare = rare; this.registryAccess = registryAccess; }
    public List<ItemListing> getGenericTrades() { return generic; }
    public List<ItemListing> getRareTrades() { return rare; }
    public RegistryAccess getRegistryAccess() { return registryAccess; }
}
