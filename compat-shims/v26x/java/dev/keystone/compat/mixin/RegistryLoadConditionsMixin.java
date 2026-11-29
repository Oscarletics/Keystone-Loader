package dev.keystone.compat.mixin;

import com.google.gson.JsonElement;
import java.io.Reader;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceManagerRegistryLoadTask;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.StrictJsonParser;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * NeoForge "neoforge:conditions" on data pack registry entries (recipes, loot tables, advancements, worldgen on 26.x):
 * an entry whose conditions fail is left out, as NeoForge does. Returning null drops it (ParallelMapTransform skips nulls).
 */
@Mixin(ResourceManagerRegistryLoadTask.class)
public abstract class RegistryLoadConditionsMixin {
    @SuppressWarnings({"rawtypes","unchecked"})
    @Inject(method = "lambda$load$2", at = @At("HEAD"), cancellable = true)
    private void keystone$conditions(FileToIdConverter lister, RegistryOps<JsonElement> ops, Identifier file, Resource res,
                                     CallbackInfoReturnable<Object> cir) {
        JsonElement json;
        try (Reader r = res.openAsReader()) { json = StrictJsonParser.parse(r); }
        catch (Exception e) { return; } // vanilla reports the parse error itself
        if (!dev.keystone.compat.neoforge.Conditions.keep(file.toString(), json)) cir.setReturnValue(null);
    }
}
