package dev.keystone.api.enchantment;

import dev.keystone.api.Identifier;
import dev.keystone.api.entity.DamageSource;
import dev.keystone.api.entity.LivingEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * An enchantment; register it with {@code Registries.enchantments()}. Keystone turns it into a data-driven enchantment
 * on 1.21+ and a registered enchantment class on 1.20.1, and runs the behaviour hooks the same way on every version.
 * The name comes from the lang key {@code enchantment.<modid>.<path>}.
 * <pre>{@code
 * Registries.enchantments().register("glowing_edge", EnchantmentDefinition.builder().target(EnchantmentTarget.WEAPON)
 *     .maxLevel(3).weight(5).damageBonus((level, target) -> level * 1.5f)
 *     .onHit((attacker, target, level) -> target.addEffect(Identifier.parse("minecraft:glowing"), 60 * level, 0)).build());
 * }</pre>
 */
public final class EnchantmentDefinition {
    /** Extra melee damage. */
    public interface DamageBonus {
        /** @param level enchantment level @param target who is hit @return damage added */ float bonus(int level, LivingEntity target);
    }
    /** Runs after a melee hit lands. */
    public interface HitHandler {
        /** @param attacker who hit (holds the enchanted item) @param target who was hit @param level enchantment level */ void onHit(LivingEntity attacker, LivingEntity target, int level);
    }
    /** Damage reduction for armor enchantments. */
    public interface Protection {
        /** @param level summed level over worn pieces @param source the damage @return fraction (0 to 1) of damage removed; Keystone caps the total at 0.8 */ float reduction(int level, DamageSource source);
    }

    private final EnchantmentTarget target;
    private final int maxLevel, weight, minBase, minPerLevel, maxBase, maxPerLevel, anvilCost;
    private final boolean treasure, curse, tradeable, discoverable;
    private final List<String> exclusiveWith;
    private final DamageBonus damageBonus; private final HitHandler onHit; private final Protection protection;

    private EnchantmentDefinition(Builder b) {
        target = b.target; maxLevel = b.maxLevel; weight = b.weight; minBase = b.minBase; minPerLevel = b.minPerLevel; maxBase = b.maxBase; maxPerLevel = b.maxPerLevel;
        anvilCost = b.anvilCost; treasure = b.treasure; curse = b.curse; tradeable = b.tradeable; discoverable = b.discoverable;
        exclusiveWith = Collections.unmodifiableList(new ArrayList<String>(b.exclusive)); damageBonus = b.damageBonus; onHit = b.onHit; protection = b.protection;
    }

    /** @return a builder (weapon, max level 1, weight 5) */ public static Builder builder() { return new Builder(); }
    /** @return which items */ public EnchantmentTarget target() { return target; }
    /** @return highest level (1 to 255) */ public int maxLevel() { return maxLevel; }
    /** @return weight in enchanting tables and loot (1 to 1024; vanilla sharpness 10, mending 2) */ public int weight() { return weight; }
    /** @return minimum enchanting cost at level 1 */ public int minCostBase() { return minBase; }
    /** @return added to the minimum cost per level above 1 */ public int minCostPerLevel() { return minPerLevel; }
    /** @return maximum enchanting cost at level 1 */ public int maxCostBase() { return maxBase; }
    /** @return added to the maximum cost per level above 1 */ public int maxCostPerLevel() { return maxPerLevel; }
    /** @return anvil cost multiplier */ public int anvilCost() { return anvilCost; }
    /** @return whether only found as loot or trades, never in enchanting tables */ public boolean treasure() { return treasure; }
    /** @return whether it is a curse (red name, kept by grindstones) */ public boolean curse() { return curse; }
    /** @return whether librarians sell it */ public boolean tradeable() { return tradeable; }
    /** @return whether it appears in random loot */ public boolean discoverable() { return discoverable; }
    /** @return enchantment ids or {@code #tags} it cannot be combined with */ public List<String> exclusiveWith() { return exclusiveWith; }
    /** @return damage bonus hook, or null */ public DamageBonus damageBonus() { return damageBonus; }
    /** @return hit hook, or null */ public HitHandler onHit() { return onHit; }
    /** @return protection hook, or null */ public Protection protection() { return protection; }

    /** Builder. */
    public static final class Builder {
        private EnchantmentTarget target = EnchantmentTarget.WEAPON;
        private int maxLevel = 1, weight = 5, minBase = 1, minPerLevel = 10, maxBase = 21, maxPerLevel = 10, anvilCost = 2;
        private boolean treasure, curse, tradeable = true, discoverable = true;
        private final List<String> exclusive = new ArrayList<String>();
        private DamageBonus damageBonus; private HitHandler onHit; private Protection protection;
        private Builder() {}
        /** @param t which items @return this */ public Builder target(EnchantmentTarget t) { target = t; return this; }
        /** @param level highest level (1 to 255) @return this */ public Builder maxLevel(int level) { if (level < 1 || level > 255) throw new IllegalArgumentException("max level is 1-255"); maxLevel = level; return this; }
        /** @param w weight (1 to 1024) @return this */ public Builder weight(int w) { if (w < 1 || w > 1024) throw new IllegalArgumentException("weight is 1-1024"); weight = w; return this; }
        /**
         * Enchanting table cost range: level L needs between {@code minBase + (L-1)*minPerLevel} and {@code maxBase + (L-1)*maxPerLevel}.
         * @param minBase min at level 1 @param minPerLevel min step @param maxBase max at level 1 @param maxPerLevel max step
         * @return this
         */
        public Builder cost(int minBase, int minPerLevel, int maxBase, int maxPerLevel) { this.minBase = minBase; this.minPerLevel = minPerLevel; this.maxBase = maxBase; this.maxPerLevel = maxPerLevel; return this; }
        /** @param cost anvil cost multiplier @return this */ public Builder anvilCost(int cost) { anvilCost = cost; return this; }
        /** Never offered by enchanting tables. @return this */ public Builder treasure() { treasure = true; return this; }
        /** A curse (implies treasure). @return this */ public Builder curse() { curse = true; treasure = true; return this; }
        /** @param t whether librarians trade it @return this */ public Builder tradeable(boolean t) { tradeable = t; return this; }
        /** @param d whether it appears in random loot @return this */ public Builder discoverable(boolean d) { discoverable = d; return this; }
        /** @param enchantments ids or {@code #tags} it is incompatible with @return this */
        public Builder exclusiveWith(String... enchantments) {
            for (String e : enchantments) exclusive.add(e.startsWith("#") ? "#" + Identifier.parse(e.substring(1)) : Identifier.parse(e).toString());
            return this;
        }
        /** @param fn extra melee damage per hit @return this */ public Builder damageBonus(DamageBonus fn) { damageBonus = fn; return this; }
        /** @param fn runs after each melee hit @return this */ public Builder onHit(HitHandler fn) { onHit = fn; return this; }
        /** @param fn damage reduction while worn @return this */ public Builder protection(Protection fn) { protection = fn; return this; }
        /** @return the definition */ public EnchantmentDefinition build() { return new EnchantmentDefinition(this); }
    }
}
