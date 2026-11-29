package dev.keystone.compat.mixin.neo;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.keystone.compat.neoforge.EnumHooks;
import dev.keystone.compat.neoforge.ItemTransformHooks;
import java.lang.reflect.Type;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Official NeoForge reads JSON keys for every modded {@link ItemDisplayContext} into the extra transform map. */
@Mixin(targets = "net.minecraft.client.resources.model.cuboid.ItemTransforms$Deserializer")
public abstract class ItemTransformsDeserializerMixin {
    @Shadow
    private ItemTransform getTransform(JsonDeserializationContext context, JsonObject object, ItemDisplayContext type) {
        throw new AssertionError();
    }

    @Inject(
            method = "deserialize(Lcom/google/gson/JsonElement;Ljava/lang/reflect/Type;Lcom/google/gson/JsonDeserializationContext;)Lnet/minecraft/client/resources/model/cuboid/ItemTransforms;",
            at = @At("RETURN"))
    private void keystone$modded(JsonElement json, Type type, JsonDeserializationContext ctx, CallbackInfoReturnable<ItemTransforms> cir) {
        if (json == null || !json.isJsonObject()) return;
        JsonObject obj = json.getAsJsonObject();
        ImmutableMap.Builder<ItemDisplayContext, ItemTransform> builder = ImmutableMap.builder();
        for (ItemDisplayContext display : ItemDisplayContext.values()) {
            if (!EnumHooks.displayContextIsModded(display)) continue;
            ItemTransform transform = getTransform(ctx, obj, display);
            ItemDisplayContext fallbackType = display;
            while (transform == ItemTransform.NO_TRANSFORM) {
                ItemDisplayContext fallback = (ItemDisplayContext) EnumHooks.displayContextFallback(fallbackType);
                if (fallback == null) break;
                fallbackType = fallback;
                transform = getTransform(ctx, obj, fallbackType);
            }
            if (transform != ItemTransform.NO_TRANSFORM) builder.put(display, transform);
        }
        ItemTransformHooks.moddedTransforms(cir.getReturnValue(), builder.build());
    }
}
