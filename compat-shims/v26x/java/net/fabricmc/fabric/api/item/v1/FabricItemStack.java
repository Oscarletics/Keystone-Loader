package net.fabricmc.fabric.api.item.v1;

import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.enchantment.Enchantment;

/** Fabric API's ItemStack methods, forwarding to the stack's {@link FabricItem}. */
public interface FabricItemStack {
    private ItemStack self() { return (ItemStack) (Object) this; }
    default ItemStackTemplate getCraftingRemainder() { return ((FabricItem) self().getItem()).getCraftingRemainder(self()); }
    default boolean canBeEnchantedWith(Holder<Enchantment> enchantment, EnchantingContext context) {
        return ((FabricItem) self().getItem()).canBeEnchantedWith(self(), enchantment, context);
    }
    default String getCreatorNamespace() { return ((FabricItem) self().getItem()).getCreatorNamespace(self()); }
}
