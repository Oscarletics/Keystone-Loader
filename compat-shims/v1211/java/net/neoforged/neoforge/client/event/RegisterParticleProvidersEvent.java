package net.neoforged.neoforge.client.event;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.*;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
public class RegisterParticleProvidersEvent extends Event implements IModBusEvent {
    private static ParticleEngine e() { return Minecraft.getInstance().particleEngine; }
    public <T extends ParticleOptions> void registerSpecial(ParticleType<T> t, ParticleProvider<T> p) { e().register(t, p); }
    public <T extends ParticleOptions> void registerSprite(ParticleType<T> t, ParticleProvider.Sprite<T> p) { e().register(t, p); }
    public <T extends ParticleOptions> void registerSpriteSet(ParticleType<T> t, ParticleEngine.SpriteParticleRegistration<T> p) {
        e().register(t, p);
        dev.keystone.compat.neoforge.ClientPatched.bindLateParticleSprites(net.minecraft.core.registries.BuiltInRegistries.PARTICLE_TYPE.getKey(t));
    }
}
