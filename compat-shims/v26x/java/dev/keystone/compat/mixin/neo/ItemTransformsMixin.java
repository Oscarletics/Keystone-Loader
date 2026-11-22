package dev.keystone.compat.mixin.neo;

import com.google.common.collect.ImmutableMap;
import dev.keystone.compat.neoforge.EnumHooks;
import dev.keystone.compat.neoforge.ItemTransformHooks;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Official NeoForge looks up transforms for modded {@link ItemDisplayContext} values, then falls back. */
@Mixin(ItemTransforms.class)
public abstract class ItemTransformsMixin {
    @Inject(method = "getTransform", at = @At("HEAD"), cancellable = true)
    private void keystone$modded(ItemDisplayContext type, CallbackInfoReturnable<ItemTransform> cir) {
        if (!EnumHooks.displayContextIsModded(type)) return;
        ImmutableMap<?, ?> map = ItemTransformHooks.moddedTransforms(this);
        if (map != null) {
            Object found = map.get(type);
            if (found instanceof ItemTransform t) {
                cir.setReturnValue(t);
                return;
            }
        }
        ItemDisplayContext fallback = (ItemDisplayContext) EnumHooks.displayContextFallback(type);
        if (fallback == null) {
            cir.setReturnValue(ItemTransform.NO_TRANSFORM);
            return;
        }
        cir.setReturnValue(((ItemTransforms) (Object) this).getTransform(fallback));
    }
}
