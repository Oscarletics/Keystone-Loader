package net.neoforged.neoforge.common;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.util.RandomSource;

/** A fixed villager trade: price (and optional second price) for a result. */
public class BasicItemListing implements VillagerTrades.ItemListing {
    protected final ItemStack price, price2, forSale;
    protected final int maxTrades, xp;
    protected final float priceMult;

    public BasicItemListing(ItemStack price, ItemStack price2, ItemStack forSale, int maxTrades, int xp, float priceMult) {
        this.price = price; this.price2 = price2; this.forSale = forSale; this.maxTrades = maxTrades; this.xp = xp; this.priceMult = priceMult;
    }
    public BasicItemListing(ItemStack price, ItemStack forSale, int maxTrades, int xp, float priceMult) { this(price, ItemStack.EMPTY, forSale, maxTrades, xp, priceMult); }
    public BasicItemListing(int emeralds, ItemStack forSale, int maxTrades, int xp, float mult) { this(new ItemStack(Items.EMERALD, emeralds), forSale, maxTrades, xp, mult); }
    public BasicItemListing(int emeralds, ItemStack forSale, int maxTrades, int xp) { this(emeralds, forSale, maxTrades, xp, 1); }

    @Override public MerchantOffer getOffer(Entity trader, RandomSource rand) {
        ItemCost a = new ItemCost(price.getItem(), price.getCount());
        java.util.Optional<ItemCost> b = price2.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of(new ItemCost(price2.getItem(), price2.getCount()));
        return new MerchantOffer(a, b, forSale.copy(), maxTrades, xp, priceMult);
    }
}
