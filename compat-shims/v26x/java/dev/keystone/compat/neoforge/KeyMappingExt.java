package dev.keystone.compat.neoforge;

import net.neoforged.neoforge.client.settings.IKeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;

/** Keystone-side view of the NeoForge KeyMapping mixin, for the constructor adapters. */
public interface KeyMappingExt {
    void setKeyConflictContext(IKeyConflictContext c);
    void keystone$setModifier(KeyModifier m);
}
