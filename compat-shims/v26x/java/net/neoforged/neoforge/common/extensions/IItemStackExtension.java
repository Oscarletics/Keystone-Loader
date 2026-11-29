package net.neoforged.neoforge.common.extensions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.AABB;

/**
 * NeoForge's ItemStack methods (26.x shapes), mixed into ItemStack by ItemStackExtMixin. Each asks the item's
 * IItemExtension, so a mod item's override answers, as on NeoForge. Members not written here are stubs.
 */
@dev.keystone.compat.StubRest
public interface IItemStackExtension extends ItemInstanceExtension {
    private ItemStack self() { return (ItemStack) (Object) this; }
    private IItemExtension item() { return (IItemExtension) self().getItem(); }
    default InteractionResult onItemUseFirst(UseOnContext context) { return item().onItemUseFirst(self(), context); }
    default boolean shouldCauseBlockBreakReset(ItemStack newStack) { return item().shouldCauseBlockBreakReset(self(), newStack); }
    default boolean isPrimaryItemFor(Holder<Enchantment> e) { return item().isPrimaryItemFor(self(), e); }
    default boolean supportsEnchantment(Holder<Enchantment> e) { return item().supportsEnchantment(self(), e); }
    default ItemEnchantments getAllEnchantments(HolderLookup.RegistryLookup<Enchantment> lookup) { return item().getAllEnchantments(self(), lookup); }
    default EquipmentSlot getEquipmentSlot() { return item().getEquipmentSlot(self()); }
    default boolean onEntitySwing(LivingEntity entity, InteractionHand hand) { return item().onEntitySwing(self(), entity, hand); }
    default void onStopUsing(LivingEntity entity, int count) { item().onStopUsing(self(), entity, count); }
    default int getEntityLifespan(Level level) { return item().getEntityLifespan(self(), level); }
    default boolean onEntityItemUpdate(ItemEntity entity) { return item().onEntityItemUpdate(self(), entity); }
    default float getXpRepairRatio() { return item().getXpRepairRatio(self()); }
    default void onAnimalArmorTick(Level level, Mob mob) { item().onAnimalArmorTick(self(), level, mob); }
    default boolean canEquip(EquipmentSlot slot, LivingEntity entity) { return item().canEquip(self(), slot, entity); }
    default boolean onDroppedByPlayer(Player player) { return item().onDroppedByPlayer(self(), player); }
    default Component getHighlightTip(Component displayName) { return item().getHighlightTip(self(), displayName); }
    default boolean doesSneakBypassUse(LevelReader level, BlockPos pos, Player player) { return self().isEmpty() || item().doesSneakBypassUse(self(), level, pos, player); }
    default boolean isCombineRepairable() { return item().isCombineRepairable(self()); }
    default boolean isPiglinCurrency() { return item().isPiglinCurrency(self()); }
    default boolean makesPiglinsNeutral(LivingEntity wearer) { return item().makesPiglinsNeutral(self(), wearer); }
    default boolean isGazeDisguise(Player player, LivingEntity entity) { return item().isGazeDisguise(self(), player, entity); }
    default boolean canWalkOnPowderedSnow(LivingEntity wearer) { return item().canWalkOnPowderedSnow(self(), wearer); }
    default AABB getSweepHitBox(Player player, Entity target) { return item().getSweepHitBox(self(), player, target); }
    default void onDestroyed(ItemEntity itemEntity, DamageSource damageSource) { item().onDestroyed(itemEntity, damageSource); }
    default boolean isNotReplaceableByPickAction(Player player, int inventorySlot) { return item().isNotReplaceableByPickAction(self(), player, inventorySlot); }
    default boolean canGrindstoneRepair() { return item().canGrindstoneRepair(self()); }
    default <T, C> T getCapability(net.neoforged.neoforge.capabilities.ItemCapability<T, C> cap, C context) { @SuppressWarnings("unchecked") T r = (T) dev.keystone.compat.neoforge.Patched.getCapability(self(), cap, context); return r; }
    default <T> T getCapability(net.neoforged.neoforge.capabilities.ItemCapability<T, Void> cap) { @SuppressWarnings("unchecked") T r = (T) dev.keystone.compat.neoforge.Patched.getCapability(self(), cap); return r; }
    default ItemAttributeModifiers getAttributeModifiers() { return self().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY); }
    default boolean canFitInsideContainerItems() { return item().canFitInsideContainerItems(self()); }
    default void onGlideDamage(LivingEntity entity, EquipmentSlot slot) { item().onGlideDamage(self(), entity, slot); }
}
