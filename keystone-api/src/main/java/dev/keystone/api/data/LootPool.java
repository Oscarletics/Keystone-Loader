package dev.keystone.api.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One pool of a loot table: it rolls {@code rolls} times and picks a weighted entry each time.
 * <pre>{@code
 * LootPool.rolls(1).item("minecraft:diamond", 1, 1, 2).item("glowberries:glow_pie", 3, 1, 4).chance(0.5f)
 * }</pre>
 */
public final class LootPool {
    /** One weighted item entry. */
    public static final class ItemEntry {
        private final String item; private final int weight, min, max;
        ItemEntry(String item, int weight, int min, int max) { this.item = item; this.weight = weight; this.min = min; this.max = max; }
        /** @return item id */ public String item() { return item; }
        /** @return weight */ public int weight() { return weight; }
        /** @return minimum count */ public int min() { return min; }
        /** @return maximum count */ public int max() { return max; }
    }

    private final int rolls;
    private final List<ItemEntry> entries = new ArrayList<ItemEntry>();
    private boolean survivesExplosion, killedByPlayer;
    private float chance = 1f;

    private LootPool(int rolls) {
        if (rolls < 1) throw new IllegalArgumentException("rolls must be at least 1");
        this.rolls = rolls;
    }

    /** @param rolls how many picks @return a new pool */
    public static LootPool rolls(int rolls) { return new LootPool(rolls); }

    /**
     * Adds a weighted entry.
     * @param item item id
     * @param weight relative weight (1 or more)
     * @param min minimum count
     * @param max maximum count
     * @return this
     */
    public LootPool item(String item, int weight, int min, int max) {
        if (weight < 1) throw new IllegalArgumentException("weight must be at least 1");
        if (min < 0 || max < min) throw new IllegalArgumentException("bad count range " + min + ".." + max);
        entries.add(new ItemEntry(Recipes.checkItem(item), weight, min, max)); return this;
    }
    /** @param item item id, one of it, weight 1 @return this */
    public LootPool item(String item) { return item(item, 1, 1, 1); }
    /** Only drops if the block survives the explosion that broke it (block tables). @return this */
    public LootPool survivesExplosion() { survivesExplosion = true; return this; }
    /** Only drops when a player killed the entity (entity tables). @return this */
    public LootPool killedByPlayer() { killedByPlayer = true; return this; }
    /** @param chance probability (0 to 1) that the pool rolls at all @return this */
    public LootPool chance(float chance) {
        if (chance <= 0 || chance > 1) throw new IllegalArgumentException("chance must be in (0, 1]");
        this.chance = chance; return this;
    }

    /** @return rolls */ public int rolls() { return rolls; }
    /** @return entries */ public List<ItemEntry> entries() { return Collections.unmodifiableList(entries); }
    /** @return survives-explosion condition */ public boolean isSurvivesExplosion() { return survivesExplosion; }
    /** @return killed-by-player condition */ public boolean isKilledByPlayer() { return killedByPlayer; }
    /** @return random chance (1 = always) */ public float chance() { return chance; }

    void check() { if (entries.isEmpty()) throw new IllegalStateException("a loot pool needs at least one item"); }
}
