package dev.keystone.compat.mixin;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * NeoForge 1.21.1 PlayerRenderer.getArmPose patch: before the final {@code return ArmPose.ITEM} (the only place
 * vanilla returns ITEM), ask the held item's IClientItemExtensions for a custom pose.
 */
@Mixin(PlayerRenderer.class)
public abstract class PlayerArmPoseMixin {
    @Inject(method = "getArmPose", at = @At("RETURN"), cancellable = true)
    private static void keystone$extensionPose(AbstractClientPlayer player, InteractionHand hand, CallbackInfoReturnable<HumanoidModel.ArmPose> cir) {
        if (cir.getReturnValue() != HumanoidModel.ArmPose.ITEM) return;
        ItemStack stack = player.getItemInHand(hand);
        HumanoidModel.ArmPose pose = IClientItemExtensions.of(stack).getArmPose(player, hand, stack);
        if (pose != null) cir.setReturnValue(pose);
    }
}
