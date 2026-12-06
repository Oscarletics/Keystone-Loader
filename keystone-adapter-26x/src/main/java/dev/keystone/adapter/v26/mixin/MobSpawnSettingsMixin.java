package dev.keystone.adapter.v26.mixin;

import dev.keystone.adapter.v26.Entities26;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.MobSpawnSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobSpawnSettings.class)
public class MobSpawnSettingsMixin {
    /** 26.3 renamed this from {@code getMobs}. */
    @Inject(method = "getMobsToSpawn", at = @At("RETURN"), cancellable = true, require = 0)
    private void keystone$natural26_3(MobCategory category, CallbackInfoReturnable<WeightedList<MobSpawnSettings.SpawnerData>> cir) {
        cir.setReturnValue(Entities26.withNatural(cir.getReturnValue(), category));
    }

    /** 26.1–26.2 name. */
    @Inject(method = "getMobs", at = @At("RETURN"), cancellable = true, require = 0)
    private void keystone$natural26_1(MobCategory category, CallbackInfoReturnable<WeightedList<MobSpawnSettings.SpawnerData>> cir) {
        cir.setReturnValue(Entities26.withNatural(cir.getReturnValue(), category));
    }
}
