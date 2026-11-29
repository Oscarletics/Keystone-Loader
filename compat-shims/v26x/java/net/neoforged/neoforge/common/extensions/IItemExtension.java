package net.neoforged.neoforge.common.extensions;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * NeoForge's Item extension methods (26.x shapes), mixed into {@link Item} by ItemExtMixin, so mod items override them
 * as on NeoForge and calls (direct or {@code super.}) link. Defaults give vanilla's answer; Keystone does not reroute
 * vanilla's own callers through them. Members not written here are stubs that throw a clear "not implemented" error.
 */
@dev.keystone.compat.StubRest
public interface IItemExtension {
    private Item self() { return (Item) (Object) this; }
    default ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) { return self().components().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY); }
    default boolean onDroppedByPlayer(ItemStack stack, Player player) { return true; }
    default Component getHighlightTip(ItemStack stack, Component displayName) { return displayName; }
    default InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) { return InteractionResult.PASS; }
    default boolean isPiglinCurrency(ItemStack stack) { return stack.is(Items.GOLD_INGOT); }
    default boolean makesPiglinsNeutral(ItemStack stack, LivingEntity wearer) { return stack.is(net.minecraft.tags.ItemTags.PIGLIN_SAFE_ARMOR); }
    default boolean isCombineRepairable(ItemStack stack) { return isDamageable(stack); }
    default float getXpRepairRatio(ItemStack stack) { return 2f; }
    default void onStopUsing(ItemStack stack, LivingEntity entity, int count) {}
    default boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) { return false; }
    default ItemStackTemplate getCraftingRemainder(ItemInstance stack) { return self().getCraftingRemainder(); }
    default int getEntityLifespan(ItemStack stack, Level level) { return 6000; }
    default boolean hasCustomEntity(ItemStack stack) { return false; }
    default Entity createEntity(Level level, Entity location, ItemStack stack) { return null; }
    default boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) { return false; }
    default boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) { return false; }
    default boolean canEquip(ItemStack stack, EquipmentSlot slot, LivingEntity entity) { return entity.getEquipmentSlotForItem(stack) == slot; }
    default EquipmentSlot getEquipmentSlot(ItemStack stack) { return null; }
    default boolean onEntitySwing(ItemStack stack, LivingEntity entity, InteractionHand hand) { return false; }
    // damage straight from the components (vanilla's ItemStack getters read them the same way)
    default int getDamage(ItemStack stack) { return Mth.clamp(stack.getOrDefault(DataComponents.DAMAGE, 0), 0, getMaxDamage(stack)); }
    default int getMaxDamage(ItemStack stack) { return stack.getOrDefault(DataComponents.MAX_DAMAGE, 0); }
    default boolean isDamaged(ItemStack stack) { return isDamageable(stack) && getDamage(stack) > 0; }
    default void setDamage(ItemStack stack, int damage) { stack.set(DataComponents.DAMAGE, Mth.clamp(damage, 0, getMaxDamage(stack))); }
    default boolean isDamageable(ItemStack stack) { return stack.has(DataComponents.MAX_DAMAGE) && !stack.has(DataComponents.UNBREAKABLE) && stack.has(DataComponents.DAMAGE); }
    /** Answered from the vanilla tool kinds (axe, pickaxe, shovel, hoe, sword tags; shears, shield, ...). */
    default boolean canPerformAction(ItemInstance stack, ItemAbility ability) { return dev.keystone.compat.neoforge.Patched26.vanillaCanPerformAction(stack, ability); }
    default int getMaxStackSize(ItemStack stack) { return stack.getOrDefault(DataComponents.MAX_STACK_SIZE, 1); }
    default boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> e) { return e.value().isPrimaryItem(stack); }
    default boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> e) { return e.value().isSupportedItem(stack); }
    default int getEnchantmentLevel(ItemInstance stack, Holder<Enchantment> e) { return stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).getLevel(e); }
    default ItemEnchantments getAllEnchantments(ItemStack stack, HolderLookup.RegistryLookup<Enchantment> lookup) { return stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY); }
    default boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) { return slotChanged || !ItemStack.isSameItemSameComponents(oldStack, newStack); }
    default boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) { return !ItemStack.isSameItemSameComponents(oldStack, newStack); }
    default boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) { return ItemStack.isSameItem(oldStack, newStack); }
    default String getCreatorModId(HolderLookup.Provider registries, ItemStack stack) { return BuiltInRegistries.ITEM.getKey(self()).getNamespace(); }
    default void onAnimalArmorTick(ItemStack stack, Level level, Mob mob) {}
    default <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<ItemStack> onBroken) { return amount; }
    default void onDestroyed(ItemEntity itemEntity, DamageSource damageSource) {}
    default boolean isGazeDisguise(ItemStack stack, Player player, LivingEntity entity) { return stack.is(net.minecraft.tags.ItemTags.GAZE_DISGUISE_EQUIPMENT); }
    default boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer) { return stack.is(Items.LEATHER_BOOTS); }
    default AABB getSweepHitBox(ItemStack stack, Player player, Entity target) { return target.getBoundingBox().inflate(1.0, 0.25, 1.0); }
    default boolean isNotReplaceableByPickAction(ItemStack stack, Player player, int inventorySlot) { return false; }
    default boolean canGrindstoneRepair(ItemStack stack) { return false; }
    default boolean canBeHurtBy(ItemStack stack, DamageSource source) { return true; }
    default ItemStack applyEnchantments(ItemStack stack, List<EnchantmentInstance> enchantments) {
        ItemStack r = stack.is(Items.BOOK) ? stack.transmuteCopy(Items.ENCHANTED_BOOK) : stack;
        for (EnchantmentInstance e : enchantments) r.enchant(e.enchantment(), e.level());
        return r;
    }
    default boolean canFitInsideContainerItems(ItemStack stack) { return self().canFitInsideContainerItems(); }
    default void onGlideDamage(ItemStack stack, LivingEntity entity, EquipmentSlot slot) {}
}
