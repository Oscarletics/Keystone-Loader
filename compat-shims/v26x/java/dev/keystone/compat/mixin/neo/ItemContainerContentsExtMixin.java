package dev.keystone.compat.mixin.neo;

import java.util.List;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.ItemContainerContents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** ItemContainerContents slot access NeoForge patches in (slot count, the item template or a copy of the stack in a slot). */
@Mixin(ItemContainerContents.class)
abstract class ItemContainerContentsExtMixin {
    @Shadow @Final private List<Optional<ItemStackTemplate>> items;
    public int getSlots() { return items.size(); }
    public Optional<ItemStackTemplate> getTemplateInSlot(int slot) { return slot >= 0 && slot < items.size() ? items.get(slot) : Optional.empty(); }
    public ItemStack getStackInSlot(int slot) { return getTemplateInSlot(slot).map(ItemStackTemplate::create).orElse(ItemStack.EMPTY); }
}
