package dev.keystone.compat.mixin.neo;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.keystone.compat.neoforge.ItemTransformHooks;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Official NeoForge applies {@code rightRotation} after scale in {@link ItemTransform#apply} and exposes the
 * fourth record component as {@code rightRotation()}.
 */
@Mixin(ItemTransform.class)
public abstract class ItemTransformMixin {
    @Inject(method = "apply", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;scale(FFF)V", shift = At.Shift.AFTER))
    private void keystone$rightRotation(boolean applyLeftHandFix, PoseStack.Pose pose, CallbackInfo ci) {
        Vector3fc right = ItemTransformHooks.rightRotation(this);
        if (right == null) return;
        float y = right.y() * (applyLeftHandFix ? -1f : 1f);
        float z = right.z() * (applyLeftHandFix ? -1f : 1f);
        pose.rotate(ItemTransformHooks.quatFromXYZ(right.x(), y, z, true));
    }

    public Vector3fc rightRotation() {
        Vector3fc right = ItemTransformHooks.rightRotation(this);
        return right != null ? right : new Vector3f();
    }
}
