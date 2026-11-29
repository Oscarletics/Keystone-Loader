package net.neoforged.neoforge.common.extensions;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.common.ItemAbility;

/** NeoForge's ItemInstance methods (ItemStack gets them through IItemStackExtension); answered by the item's IItemExtension. */
@dev.keystone.compat.StubRest
public interface ItemInstanceExtension {
    private ItemInstance self() { return (ItemInstance) this; }
    private IItemExtension item() { return (IItemExtension) self().typeHolder().value(); }
    default boolean canPerformAction(ItemAbility ability) { return item().canPerformAction(self(), ability); }
    default ItemEnchantments getTagEnchantments() { return self().getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY); }
    default int getEnchantmentLevel(Holder<Enchantment> e) { return item().getEnchantmentLevel(self(), e); }
    default ItemStackTemplate getCraftingRemainder() { return item().getCraftingRemainder(self()); }
}
