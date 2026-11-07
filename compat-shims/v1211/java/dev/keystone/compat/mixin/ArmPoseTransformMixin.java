package dev.keystone.compat.mixin;

import dev.keystone.compat.neoforge.EnumHooks;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.IArmPoseTransformer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NeoForge 1.21.1 HumanoidModel patch: the arm-pose switches gain a default branch calling
 * {@code pose.applyTransform(model, entity, arm)}. Vanilla poses have no transformer, so only ArmPose entries added
 * through enumextensions.json (ordinals past the vanilla table, i.e. the default branch) do anything here.
 */
@Mixin(HumanoidModel.class)
public abstract class ArmPoseTransformMixin<T extends LivingEntity> {
    @Shadow public HumanoidModel.ArmPose rightArmPose;
    @Shadow public HumanoidModel.ArmPose leftArmPose;

    @Inject(method = "poseRightArm", at = @At("RETURN"))
    private void keystone$customRight(T entity, CallbackInfo ci) {
        keystone$apply(rightArmPose, entity, HumanoidArm.RIGHT);
    }

    @Inject(method = "poseLeftArm", at = @At("RETURN"))
    private void keystone$customLeft(T entity, CallbackInfo ci) {
        keystone$apply(leftArmPose, entity, HumanoidArm.LEFT);
    }

    private void keystone$apply(HumanoidModel.ArmPose pose, T entity, HumanoidArm arm) {
        Object t = pose == null ? null : EnumHooks.armPoseTransformer(pose);
        if (t != null) ((IArmPoseTransformer) t).applyTransform((HumanoidModel<?>) (Object) this, entity, arm);
    }
}
