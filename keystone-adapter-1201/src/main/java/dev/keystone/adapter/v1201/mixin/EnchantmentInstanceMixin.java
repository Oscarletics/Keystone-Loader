package dev.keystone.adapter.v1201.mixin;

import dev.keystone.adapter.v1201.Enchant1201;
import net.minecraft.util.random.Weight;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Enchanting-table and loot selection weigh each candidate by its rarity (10, 5, 2 or 1). Keystone enchantments
 * declare any weight, so this overrides the weight an enchantment instance reports.
 */
@Mixin(EnchantmentInstance.class)
public abstract class EnchantmentInstanceMixin {
    @Shadow public Enchantment enchantment;

    /** @return the exact weight for Keystone enchantments, the rarity's weight otherwise */
    public Weight getWeight() {
        int exact = Enchant1201.exactWeight(this.enchantment);
        return Weight.of(exact > 0 ? exact : this.enchantment.getRarity().getWeight());
    }
}
