package dev.keystone.adapter.v26.mixin;

import dev.keystone.adapter.v26.Fx26;
import dev.keystone.adapter.v26.KeystoneSpriteParticle;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleResources.class)
public abstract class ParticleResourcesMixin {
    @Inject(method = "registerProviders()V", at = @At("TAIL"), require = 0)
    private void keystone$registerCustom(CallbackInfo ci) {
        try {
            var m = ParticleResources.class.getDeclaredMethod("register",
                    ParticleType.class, ParticleResources.SpriteParticleRegistration.class);
            m.setAccessible(true);
            for (SimpleParticleType t : Fx26.customSimpleTypes()) {
                ParticleResources.SpriteParticleRegistration<SimpleParticleType> reg =
                        sprites -> (type, level, x, y, z, vx, vy, vz, random) ->
                                new KeystoneSpriteParticle(level, x, y, z, vx, vy, vz, sprites.get(random));
                m.invoke(this, t, reg);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not register custom particles", e);
        }
    }

    @Inject(method = "bootstrap(Lnet/minecraft/core/WritableRegistry;)V", at = @At("TAIL"), require = 0)
    private static void keystone$registerCustom264(WritableRegistry<?> registry, CallbackInfo ci) {
        try {
            var m = ParticleResources.class.getDeclaredMethod("register",
                    WritableRegistry.class, ParticleType.class, ParticleResources.SpriteParticleRegistration.class);
            m.setAccessible(true);
            for (SimpleParticleType t : Fx26.customSimpleTypes()) {
                ParticleResources.SpriteParticleRegistration<SimpleParticleType> reg =
                        sprites -> (type, level, x, y, z, vx, vy, vz, random) ->
                                new KeystoneSpriteParticle(level, x, y, z, vx, vy, vz, sprites.get(random));
                m.invoke(null, registry, t, reg);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not register custom particles (26.4)", e);
        }
    }
}
