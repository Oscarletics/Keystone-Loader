package net.neoforged.neoforge.common.extensions;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * The subset of NeoForge's Item extension methods Keystone supports, mixed into {@link Item}. Mod items override
 * these as on NeoForge; Keystone's ItemStack extension and a few vanilla hooks (furnace fuel) consult them.
 */
public interface IItemExtension {
    private Item self() { return (Item) (Object) this; }
    default boolean isBookEnchantable(ItemStack stack, ItemStack book) { return true; }
    default String getCreatorModId(ItemStack stack) { return BuiltInRegistries.ITEM.getKey(self()).getNamespace(); }
    default boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> e) { return e.value().isSupportedItem(stack); }
    default boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> e) { return e.value().isPrimaryItem(stack); }
    default boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) { return slotChanged || !ItemStack.isSameItemSameComponents(oldStack, newStack); }
    default FoodProperties getFoodProperties(ItemStack stack, LivingEntity entity) { return stack.get(DataComponents.FOOD); }
    /** @return burn time in ticks, or -1 to use the vanilla fuel table */
    default int getBurnTime(ItemStack stack, RecipeType<?> type) { return -1; }
}
