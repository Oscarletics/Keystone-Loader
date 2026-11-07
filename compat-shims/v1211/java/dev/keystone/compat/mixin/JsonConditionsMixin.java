package dev.keystone.compat.mixin;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge "neoforge:conditions" on recipes, loot tables, advancements and other JSON data. */
@Mixin(SimpleJsonResourceReloadListener.class)
abstract class JsonConditionsMixin {
    @Inject(method = "scanDirectory", at = @At("TAIL"))
    private static void keystone$conditions(ResourceManager rm, String dir, Gson gson, Map<ResourceLocation, JsonElement> out, CallbackInfo ci) { dev.keystone.compat.neoforge.Conditions.filter(dir, out); }
}
