package net.neoforged.neoforge.event.village;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.neoforged.bus.api.Event;

/** Posted once per villager profession when server data loads (see {@code dev.keystone.compat.neoforge.Trades}). Levels 1-5 are mutable lists. */
public class VillagerTradesEvent extends Event {
    protected Int2ObjectMap<List<ItemListing>> trades;
    protected VillagerProfession type;
    private final RegistryAccess registryAccess;
    public VillagerTradesEvent(Int2ObjectMap<List<ItemListing>> trades, VillagerProfession type) { this(trades, type, null); }
    public VillagerTradesEvent(Int2ObjectMap<List<ItemListing>> trades, VillagerProfession type, RegistryAccess registryAccess) { this.trades = trades; this.type = type; this.registryAccess = registryAccess; }
    public Int2ObjectMap<List<ItemListing>> getTrades() { return trades; }
    public VillagerProfession getType() { return type; }
    public RegistryAccess getRegistryAccess() { return registryAccess; }
}
