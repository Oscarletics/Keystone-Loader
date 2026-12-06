package dev.keystone.api.sound;

import dev.keystone.api.Identifier;

/** A registered sound event. */
public interface SoundEvent {
    /**
     * @return sound id, e.g. {@code glowberries:glow_chime}
     */
    Identifier id();
}
