package net.neoforged.neoforge.common.extensions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.ItemAbility;
import dev.keystone.compat.neoforge.Patched;

/**
 * Methods NeoForge adds to ItemStack. Keystone's ItemStack implements this (ItemStackExtMixin), so direct calls and
 * method references both work; answers come from vanilla behaviour (Keystone does not patch the game's callers).
 */
public interface IItemStackExtension {
    private ItemStack self() { return (ItemStack) (Object) this; }
    default ItemStack getCraftingRemainingItem() { return Patched.getCraftingRemainingItem(self()); }
    default boolean hasCraftingRemainingItem() { return Patched.hasCraftingRemainingItem(self()); }
    default int getBurnTime(RecipeType<?> type) {
        int t = ((IItemExtension) self().getItem()).getBurnTime(self(), type);
        return t >= 0 ? t : net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.getFuel().getOrDefault(self().getItem(), 0);
    }
    default boolean supportsEnchantment(Holder<Enchantment> e) { return ((IItemExtension) self().getItem()).supportsEnchantment(self(), e); }
    default boolean isPrimaryItemFor(Holder<Enchantment> e) { return ((IItemExtension) self().getItem()).isPrimaryItemFor(self(), e); }
    default boolean isBookEnchantable(ItemStack book) { return ((IItemExtension) self().getItem()).isBookEnchantable(self(), book); }
    default <T> T getOrDefault(java.util.function.Supplier<? extends net.minecraft.core.component.DataComponentType<? extends T>> t, T d) { return self().getOrDefault(t.get(), d); }
    default void hurtAndBreak(int amount, net.minecraft.server.level.ServerLevel level, LivingEntity e, java.util.function.Consumer<Item> onBreak) {
        self().hurtAndBreak(amount, level, e instanceof net.minecraft.server.level.ServerPlayer sp ? sp : null, onBreak);
    }
    default InteractionResult onItemUseFirst(UseOnContext context) { return InteractionResult.PASS; }
    default boolean canPerformAction(ItemAbility a) { return Patched.canPerformAction(self(), a); }
    default boolean shouldCauseBlockBreakReset(ItemStack newStack) { return !ItemStack.isSameItemSameComponents(self(), newStack); }
    default int getEnchantmentLevel(Holder<Enchantment> e) { return EnchantmentHelper.getItemEnchantmentLevel(e, self()); }
    default ItemEnchantments getAllEnchantments(HolderLookup.RegistryLookup<Enchantment> lookup) { return self().getEnchantments(); }
    default int getEnchantmentValue() { return self().getItem().getEnchantmentValue(); }
    default EquipmentSlot getEquipmentSlot() { return null; }
    default boolean canDisableShield(ItemStack shield, LivingEntity entity, LivingEntity attacker) { return self().getItem() instanceof AxeItem; }
    default boolean onEntitySwing(LivingEntity entity) { return false; }
    default boolean onEntitySwing(LivingEntity entity, InteractionHand hand) { return false; }
    default void onStopUsing(LivingEntity entity, int count) {}
    default int getEntityLifespan(Level level) { return 6000; }
    default boolean onEntityItemUpdate(ItemEntity entity) { return false; }
    default float getXpRepairRatio() { return 2f; }
    default void onAnimalArmorTick(Level level, Mob horse) {}
    default boolean canEquip(EquipmentSlot slot, LivingEntity entity) { return entity.getEquipmentSlotForItem(self()) == slot; }
    default boolean onDroppedByPlayer(Player player) { return true; }
    default Component getHighlightTip(Component displayName) { return displayName; }
    default boolean doesSneakBypassUse(net.minecraft.world.level.LevelReader level, BlockPos pos, Player player) { return false; }
    default boolean isRepairable() { return self().isDamageableItem(); }
    default boolean isPiglinCurrency() { return self().is(Items.GOLD_INGOT); }
    default boolean makesPiglinsNeutral(LivingEntity wearer) { return self().getItem() instanceof ArmorItem a && a.getMaterial().is(ArmorMaterials.GOLD); }
    default boolean isEnderMask(Player player, EnderMan enderman) { return self().is(net.minecraft.world.level.block.Blocks.CARVED_PUMPKIN.asItem()); }
    default boolean canElytraFly(LivingEntity entity) { return self().is(Items.ELYTRA) && ElytraItem.isFlyEnabled(self()); }
    default boolean elytraFlightTick(LivingEntity entity, int flightTicks) { return canElytraFly(entity); }
    default boolean canWalkOnPowderedSnow(LivingEntity wearer) { return self().is(Items.LEATHER_BOOTS); }
    default AABB getSweepHitBox(Player player, Entity target) { return target.getBoundingBox().inflate(1.0, 0.25, 1.0); }
    default void onDestroyed(ItemEntity itemEntity, DamageSource damageSource) {}
    default FoodProperties getFoodProperties(LivingEntity entity) { return ((IItemExtension) self().getItem()).getFoodProperties(self(), entity); }
    default boolean isNotReplaceableByPickAction(Player player, int inventorySlot) { return false; }
    default boolean canGrindstoneRepair() { return false; }
    default <T, C> T getCapability(net.neoforged.neoforge.capabilities.ItemCapability<T, C> cap, C context) { @SuppressWarnings("unchecked") T r = (T) Patched.getCapability(self(), cap, context); return r; }
    default <T> T getCapability(net.neoforged.neoforge.capabilities.ItemCapability<T, Void> cap) { @SuppressWarnings("unchecked") T r = (T) Patched.getCapability(self(), cap); return r; }
    default ItemAttributeModifiers getAttributeModifiers() { return self().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY); }
    default boolean canFitInsideContainerItems() { return self().getItem().canFitInsideContainerItems(); }
}
