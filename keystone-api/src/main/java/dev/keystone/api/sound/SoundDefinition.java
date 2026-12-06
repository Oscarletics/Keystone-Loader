package dev.keystone.api.sound;

/** Description of a custom sound event. The actual samples live in the mod's {@code sounds.json} and assets. */
public final class SoundDefinition {
    private static final SoundDefinition DEFAULT = new SoundDefinition();
    private SoundDefinition() {}
    /**
     * @return a default definition (variable-range event; wire samples in {@code assets/<mod>/sounds.json})
     */
    public static SoundDefinition of() { return DEFAULT; }
}
