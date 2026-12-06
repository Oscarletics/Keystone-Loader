package dev.keystone.adapter.v1211.mixin;

import dev.keystone.adapter.v1211.Entities1211;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.MobSpawnSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobSpawnSettings.class)
public class MobSpawnSettingsMixin {
    @Inject(method = "getMobs", at = @At("RETURN"), cancellable = true)
    private void keystone$natural(MobCategory category, CallbackInfoReturnable<WeightedRandomList<MobSpawnSettings.SpawnerData>> cir) {
        cir.setReturnValue(Entities1211.withNatural(cir.getReturnValue(), category));
    }
}
