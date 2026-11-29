package net.fabricmc.fabric.api.item.v1;

import net.minecraft.core.Holder;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Fabric API's per-item hooks, implemented by every Item. Keystone provides the defaults so mods can call them;
 * vanilla code does not consult overrides (enchanting tables and anvils use vanilla's rules).
 */
public interface FabricItem {
    default boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) { return true; }
    default boolean allowContinuingBlockBreaking(Player player, ItemStack oldStack, ItemStack newStack) { return false; }
    default ItemStackTemplate getCraftingRemainder(ItemStack stack) { return ((Item) this).getCraftingRemainder(); }
    default boolean canBeEnchantedWith(ItemStack stack, Holder<Enchantment> enchantment, EnchantingContext context) {
        return context == EnchantingContext.PRIMARY ? enchantment.value().isPrimaryItem(stack) : enchantment.value().canEnchant(stack);
    }
    default String getCreatorNamespace(ItemStack stack) { return stack.typeHolder().unwrapKey().map(k -> k.identifier().getNamespace()).orElse("minecraft"); }
}
