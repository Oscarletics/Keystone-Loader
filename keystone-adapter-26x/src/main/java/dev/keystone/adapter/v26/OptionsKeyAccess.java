package dev.keystone.adapter.v26;

import net.minecraft.client.KeyMapping;

/** Accessor implemented by {@code OptionsMixin}. */
public interface OptionsKeyAccess {
    /**
     * @param mappings expanded key-mapping array
     */
    void keystone$setKeyMappings(KeyMapping[] mappings);
}
