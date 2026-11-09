package dev.keystone.compat.neoforge;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.*;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;

/**
 * NeoForge's VillagerTradingManager: on each server data load, rebuilds villager and wandering trader trades from a copy
 * of vanilla's tables, posts VillagerTradesEvent (per profession, levels 1-5) and WandererTradesEvent (generic, rare),
 * and writes the results back to {@link VillagerTrades#TRADES} / {@link VillagerTrades#WANDERING_TRADER_TRADES}.
 * Starting from the vanilla copy each time means mods' trades are never added twice. Like NeoForge 21.1, the
 * experimental "trade rebalance" tables are left as they are.
 */
public final class Trades {
    private Trades() {}
    private static Map<VillagerProfession, Int2ObjectMap<ItemListing[]>> vanilla;
    private static Int2ObjectMap<ItemListing[]> vanillaWanderer;

    public static synchronized void load(RegistryAccess access) {
        if (vanilla == null) {
            vanilla = new HashMap<>();
            VillagerTrades.TRADES.forEach((p, m) -> vanilla.put(p, new Int2ObjectOpenHashMap<>(m)));
            vanillaWanderer = new Int2ObjectOpenHashMap<>(VillagerTrades.WANDERING_TRADER_TRADES);
        }
        List<ItemListing> generic = NonNullList.create(), rare = NonNullList.create();
        Collections.addAll(generic, vanillaWanderer.getOrDefault(1, new ItemListing[0]));
        Collections.addAll(rare, vanillaWanderer.getOrDefault(2, new ItemListing[0]));
        NeoForge.EVENT_BUS.post(new WandererTradesEvent(generic, rare, access));
        VillagerTrades.WANDERING_TRADER_TRADES.put(1, generic.toArray(new ItemListing[0]));
        VillagerTrades.WANDERING_TRADER_TRADES.put(2, rare.toArray(new ItemListing[0]));

        for (VillagerProfession prof : BuiltInRegistries.VILLAGER_PROFESSION) {
            Int2ObjectMap<ItemListing[]> trades = vanilla.getOrDefault(prof, new Int2ObjectOpenHashMap<>());
            Int2ObjectMap<List<ItemListing>> mutable = new Int2ObjectOpenHashMap<>();
            for (int i = 1; i < 6; i++) mutable.put(i, NonNullList.create());
            for (Int2ObjectMap.Entry<ItemListing[]> e : trades.int2ObjectEntrySet())
                Collections.addAll(mutable.computeIfAbsent(e.getIntKey(), k -> NonNullList.create()), e.getValue());
            NeoForge.EVENT_BUS.post(new VillagerTradesEvent(mutable, prof, access));
            Int2ObjectMap<ItemListing[]> out = new Int2ObjectOpenHashMap<>();
            for (Int2ObjectMap.Entry<List<ItemListing>> e : mutable.int2ObjectEntrySet()) out.put(e.getIntKey(), e.getValue().toArray(new ItemListing[0]));
            VillagerTrades.TRADES.put(prof, out);
        }
    }
}
