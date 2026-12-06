package dev.keystone.adapter.v26;

/** Public subclass so we can construct vanilla's protected {@code SimpleParticleType} ctor. */
public final class KeystoneSimpleParticleType extends net.minecraft.core.particles.SimpleParticleType {
    public KeystoneSimpleParticleType(boolean overrideLimiter) { super(overrideLimiter); }
}
