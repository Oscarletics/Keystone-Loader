package net.neoforged.neoforge.client.extensions.common;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Client item rendering hooks. Keystone honours {@link #getCustomRenderer()} for built-in-entity item models; the
 * other hooks are answered with vanilla behaviour (arm poses and hand transforms are not applied yet).
 */
public interface IClientItemExtensions {
    IClientItemExtensions DEFAULT = new IClientItemExtensions() {};
    /** Filled by RegisterClientExtensionsEvent. */
    Map<Item, IClientItemExtensions> KEYSTONE$BY_ITEM = new ConcurrentHashMap<>();

    static IClientItemExtensions of(ItemStack stack) { return of(stack.getItem()); }
    static IClientItemExtensions of(Item item) { return KEYSTONE$BY_ITEM.getOrDefault(item, DEFAULT); }

    default Font getFont(ItemStack stack, FontContext context) { return null; }
    default HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) { return null; }
    default boolean applyForgeHandTransform(com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.player.LocalPlayer player, net.minecraft.world.entity.HumanoidArm arm, ItemStack stack, float partialTick, float equipProgress, float swingProgress) { return false; }
    /** @return the renderer for built-in-entity item models, or null for vanilla's */
    default BlockEntityWithoutLevelRenderer getCustomRenderer() { return null; }

    enum FontContext { ITEM_COUNT, TOOLTIP, SELECTED_ITEM_NAME }
}
