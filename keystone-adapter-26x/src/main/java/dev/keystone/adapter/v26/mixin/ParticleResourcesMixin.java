package dev.keystone.adapter.v26.mixin;

import dev.keystone.adapter.v26.Fx26;
import dev.keystone.adapter.v26.KeystoneSpriteParticle;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleResources.class)
public abstract class ParticleResourcesMixin {
    @Shadow
    public abstract <T extends ParticleOptions> void register(ParticleType<T> type, ParticleResources.SpriteParticleRegistration<T> registration);

    @Inject(method = "registerProviders", at = @At("TAIL"))
    private void keystone$registerCustom(CallbackInfo ci) {
        for (SimpleParticleType t : Fx26.customSimpleTypes()) {
            register(t, sprites -> (type, level, x, y, z, vx, vy, vz, random) ->
                    new KeystoneSpriteParticle(level, x, y, z, vx, vy, vz, sprites.get(random)));
        }
    }
}
