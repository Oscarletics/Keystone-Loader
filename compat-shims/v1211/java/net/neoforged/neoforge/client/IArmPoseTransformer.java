package net.neoforged.neoforge.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

/** Keystone shim (NeoForge 1.21.1 API): custom arm pose for an ArmPose added via enumextensions.json. */
public interface IArmPoseTransformer {
    void applyTransform(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm);
}
