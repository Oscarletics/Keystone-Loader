package dev.keystone.api.particle;

/**
 * Description of a custom simple particle type. The sprite list lives in
 * {@code assets/<mod>/particles/<path>.json} and the textures in
 * {@code assets/<mod>/textures/particle/}.
 */
public final class ParticleDefinition {
    private static final ParticleDefinition DEFAULT = new ParticleDefinition();
    private ParticleDefinition() {}
    /**
     * @return a default simple (no extra packet data) particle type
     */
    public static ParticleDefinition of() { return DEFAULT; }
}
