package dev.keystone.compat.mixin.neo;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.keystone.compat.neoforge.ItemTransformHooks;
import java.lang.reflect.Type;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.util.GsonHelper;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Official NeoForge reads a {@code right_rotation} vector from item-transform JSON. */
@Mixin(targets = "net.minecraft.client.resources.model.cuboid.ItemTransform$Deserializer")
public abstract class ItemTransformDeserializerMixin {
    @Inject(
            method = "deserialize(Lcom/google/gson/JsonElement;Ljava/lang/reflect/Type;Lcom/google/gson/JsonDeserializationContext;)Lnet/minecraft/client/resources/model/cuboid/ItemTransform;",
            at = @At("RETURN"))
    private void keystone$rightRotation(JsonElement json, Type type, JsonDeserializationContext ctx, CallbackInfoReturnable<ItemTransform> cir) {
        if (json == null || !json.isJsonObject()) return;
        JsonObject obj = json.getAsJsonObject();
        if (!obj.has("right_rotation")) return;
        ItemTransformHooks.rightRotation(cir.getReturnValue(), vector3f(obj, "right_rotation"));
    }

    private static Vector3f vector3f(JsonObject obj, String key) {
        var arr = GsonHelper.getAsJsonArray(obj, key);
        if (arr.size() != 3) return new Vector3f();
        return new Vector3f(GsonHelper.convertToFloat(arr.get(0), key + "[0]"),
                GsonHelper.convertToFloat(arr.get(1), key + "[1]"),
                GsonHelper.convertToFloat(arr.get(2), key + "[2]"));
    }
}
