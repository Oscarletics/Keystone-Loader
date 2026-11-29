package net.neoforged.neoforge.client.event;

import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

public class RegisterParticleProvidersEvent extends Event implements IModBusEvent {
    private final ParticleResources resources;
    public RegisterParticleProvidersEvent(ParticleResources resources) { this.resources = resources; }
    public <T extends ParticleOptions> void registerSpecial(ParticleType<T> t, ParticleProvider<T> p) { resources.register(t, p); }
    public <T extends ParticleOptions> void registerSpriteSet(ParticleType<T> t, ParticleResources.SpriteParticleRegistration<T> p) { resources.register(t, p); }
}
