package dev.keystone.adapter.v1211.mixin;

import dev.keystone.adapter.v1211.Fx1211;
import dev.keystone.adapter.v1211.KeystoneSpriteParticle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
    @Shadow
    public abstract <T extends ParticleOptions> void register(ParticleType<T> type, ParticleEngine.SpriteParticleRegistration<T> registration);

    @Inject(method = "registerProviders", at = @At("TAIL"))
    private void keystone$registerCustom(CallbackInfo ci) {
        for (SimpleParticleType t : Fx1211.customSimpleTypes()) {
            register(t, sprites -> (type, level, x, y, z, vx, vy, vz) -> {
                var p = new KeystoneSpriteParticle(level, x, y, z, vx, vy, vz);
                p.pickSprite(sprites);
                return p;
            });
        }
    }
}
