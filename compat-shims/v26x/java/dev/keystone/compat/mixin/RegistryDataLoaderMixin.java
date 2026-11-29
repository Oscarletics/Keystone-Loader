package dev.keystone.compat.mixin;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.RegistryDataLoader;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Makes vanilla's data pack registry lists mutable so mod registries (NewDatapackRegistryEvent) can be appended. */
@Mixin(RegistryDataLoader.class)
public abstract class RegistryDataLoaderMixin {
    @Shadow @Final @Mutable public static List<RegistryDataLoader.RegistryData<?>> WORLD_REGISTRIES;
    @Shadow @Final @Mutable public static List<RegistryDataLoader.RegistryData<?>> RELOADABLE_REGISTRIES;
    @Shadow @Final @Mutable public static List<RegistryDataLoader.RegistryData<?>> SYNCHRONIZED_REGISTRIES;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void keystone$mutable(CallbackInfo ci) {
        WORLD_REGISTRIES = new ArrayList<>(WORLD_REGISTRIES);
        RELOADABLE_REGISTRIES = new ArrayList<>(RELOADABLE_REGISTRIES);
        SYNCHRONIZED_REGISTRIES = new ArrayList<>(SYNCHRONIZED_REGISTRIES);
    }
}
